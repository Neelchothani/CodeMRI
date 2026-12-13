from collections import Counter, defaultdict
from pathlib import PurePosixPath
from typing import Optional

from app.modules.dependencies.models import (
    DependencyGraphData,
    DependencyGraphEdge,
    DependencyGraphNode,
    FileDependencyMetrics,
    FunctionCallEdge,
    ResolvedDependencyEdge,
)
from app.modules.parsers.models import ParsedFileResult


def _tarjan_scc(nodes: list[str], adjacency: dict[str, set[str]]) -> list[list[str]]:
    """Compute strongly connected components using iterative/recursive Tarjan's algorithm."""
    index_counter = 0
    indices: dict[str, int] = {}
    lowlink: dict[str, int] = {}
    stack: list[str] = []
    on_stack: set[str] = set()
    sccs: list[list[str]] = []

    import sys
    old_limit = sys.getrecursionlimit()
    if len(nodes) + 100 > old_limit:
        sys.setrecursionlimit(len(nodes) + 200)

    def strongconnect(v: str) -> None:
        nonlocal index_counter
        indices[v] = index_counter
        lowlink[v] = index_counter
        index_counter += 1
        stack.append(v)
        on_stack.add(v)

        for w in sorted(adjacency.get(v, ())):
            if w not in indices:
                strongconnect(w)
                lowlink[v] = min(lowlink[v], lowlink[w])
            elif w in on_stack:
                lowlink[v] = min(lowlink[v], indices[w])

        if lowlink[v] == indices[v]:
            component: list[str] = []
            while True:
                w = stack.pop()
                on_stack.remove(w)
                component.append(w)
                if w == v:
                    break
            sccs.append(sorted(component))

    try:
        for node in sorted(nodes):
            if node not in indices:
                strongconnect(node)
    finally:
        sys.setrecursionlimit(old_limit)

    return sccs


def _compute_scc_depths(
    sccs: list[list[str]],
    node_to_scc: dict[str, int],
    adjacency: dict[str, set[str]],
) -> dict[int, int]:
    """
    Compute longest dependency chain depth on the condensation DAG of SCCs.
    A leaf node with no outgoing internal dependencies has depth 0.
    """
    num_sccs = len(sccs)
    scc_adj: dict[int, set[int]] = defaultdict(set)
    for src, targets in adjacency.items():
        u = node_to_scc[src]
        for dst in targets:
            v = node_to_scc[dst]
            if u != v:
                scc_adj[u].add(v)

    memo: dict[int, int] = {}

    def depth(u: int) -> int:
        if u in memo:
            return memo[u]
        neighbors = scc_adj.get(u)
        if not neighbors:
            memo[u] = 0
            return 0
        d = 1 + max(depth(v) for v in neighbors)
        memo[u] = d
        return d

    for idx in range(num_sccs):
        depth(idx)
    return memo


def build_dependency_graph_and_metrics(
    *,
    files: list[ParsedFileResult],
    dependency_edges: list[ResolvedDependencyEdge],
    function_calls: list[FunctionCallEdge],
    file_to_component: Optional[dict[str, str]] = None,
) -> tuple[DependencyGraphData, list[FileDependencyMetrics]]:
    """
    Construct the directed dependency graph, detect SCCs / circular dependencies,
    and calculate per-file structural coupling and centrality metrics.
    """
    file_paths = [f.file_path for f in files]
    file_lang = {f.file_path: f.language for f in files}
    comp_map = file_to_component or {}

    # Adjacency & edge counters over internal file -> file import relationships
    internal_adj: dict[str, set[str]] = defaultdict(set)
    internal_rev: dict[str, set[str]] = defaultdict(set)
    in_degree_counts: Counter[str] = Counter()
    out_degree_counts: Counter[str] = Counter()
    internal_dep_counts: Counter[str] = Counter()
    external_dep_counts: Counter[str] = Counter()
    unresolved_dep_counts: Counter[str] = Counter()
    outgoing_target_freq: dict[str, Counter[str]] = defaultdict(Counter)

    graph_edges: list[DependencyGraphEdge] = []
    external_nodes_map: dict[str, DependencyGraphNode] = {}

    for idx, edge in enumerate(dependency_edges):
        src = edge.source_file
        if edge.resolution_status == "INTERNAL" and edge.target_file:
            dst = edge.target_file
            internal_dep_counts[src] += 1
            out_degree_counts[src] += 1
            in_degree_counts[dst] += 1
            internal_adj[src].add(dst)
            internal_rev[dst].add(src)
            outgoing_target_freq[src][dst] += 1
            graph_edges.append(
                DependencyGraphEdge(
                    id=f"imp-{idx}",
                    source=src,
                    target=dst,
                    relationship_type="IMPORT",
                    resolution_status=edge.resolution_status,
                    language=edge.language,
                    label=edge.imported_symbol or edge.dependency_type,
                    confidence=edge.confidence,
                )
            )
        elif edge.resolution_status == "EXTERNAL":
            external_dep_counts[src] += 1
            ext_id = f"ext:{edge.target_identifier}"
            outgoing_target_freq[src][ext_id] += 1
            if ext_id not in external_nodes_map:
                external_nodes_map[ext_id] = DependencyGraphNode(
                    id=ext_id,
                    label=edge.target_identifier,
                    node_type="EXTERNAL_PACKAGE",
                    language=edge.language,
                )
            graph_edges.append(
                DependencyGraphEdge(
                    id=f"imp-{idx}",
                    source=src,
                    target=ext_id,
                    relationship_type="IMPORT",
                    resolution_status=edge.resolution_status,
                    language=edge.language,
                    label=edge.imported_symbol or "EXTERNAL",
                    confidence=edge.confidence,
                )
            )
        else:
            unresolved_dep_counts[src] += 1

    # Add resolved cross-file function-call edges to graph visualization
    seen_call_graph_edges: set[tuple[str, str, str]] = set()
    for idx, call in enumerate(function_calls):
        if call.resolution_status == "RESOLVED_CROSS_FILE" and call.callee_file:
            key = (call.caller_file, call.callee_file, call.callee_function)
            if key in seen_call_graph_edges:
                continue
            seen_call_graph_edges.add(key)
            graph_edges.append(
                DependencyGraphEdge(
                    id=f"call-{idx}",
                    source=call.caller_file,
                    target=call.callee_file,
                    relationship_type="FUNCTION_CALL",
                    resolution_status=call.resolution_status,
                    language=file_lang.get(call.caller_file),
                    label=f"calls {call.callee_function}()",
                    confidence=call.confidence,
                )
            )

    sccs = _tarjan_scc(file_paths, internal_adj)
    node_to_scc: dict[str, int] = {}
    circular_groups: list[list[str]] = []
    circular_nodes: set[str] = set()

    for scc_idx, comp in enumerate(sccs):
        for node in comp:
            node_to_scc[node] = scc_idx
        is_self_loop = len(comp) == 1 and comp[0] in internal_adj.get(comp[0], set())
        if len(comp) >= 2 or is_self_loop:
            circular_groups.append(comp)
            circular_nodes.update(comp)

    scc_depths = _compute_scc_depths(sccs, node_to_scc, internal_adj)
    total_files = len(file_paths)
    norm_denom = max(1, 2 * (total_files - 1))

    metrics_list: list[FileDependencyMetrics] = []
    file_nodes: list[DependencyGraphNode] = []

    for path in sorted(file_paths):
        fan_in = len(internal_rev.get(path, set()))
        fan_out = len(internal_adj.get(path, set()))
        in_deg = in_degree_counts[path]
        out_deg = out_degree_counts[path]
        scc_id = node_to_scc.get(path, 0)
        depth = scc_depths.get(scc_id, 0)
        is_circ = path in circular_nodes

        # Dependency concentration (Herfindahl index over outgoing targets)
        target_counts = outgoing_target_freq.get(path)
        if target_counts:
            total_out = sum(target_counts.values())
            concentration = sum((c / total_out) ** 2 for c in target_counts.values())
        else:
            concentration = 0.0

        centrality = round((fan_in + fan_out) / norm_denom, 4) if total_files > 1 else 0.0

        metrics_list.append(
            FileDependencyMetrics(
                file_path=path,
                language=file_lang[path],
                in_degree=in_deg,
                out_degree=out_deg,
                fan_in=fan_in,
                fan_out=fan_out,
                internal_dependency_count=internal_dep_counts[path],
                external_dependency_count=external_dep_counts[path],
                unresolved_dependency_count=unresolved_dep_counts[path],
                dependency_depth=depth,
                dependency_concentration=round(concentration, 4),
                structural_centrality=centrality,
                scc_id=scc_id,
                is_circular=is_circ,
            )
        )

        file_nodes.append(
            DependencyGraphNode(
                id=path,
                label=PurePosixPath(path).name,
                node_type="FILE",
                language=file_lang[path],
                component_name=comp_map.get(path),
                in_degree=in_deg,
                out_degree=out_deg,
                fan_in=fan_in,
                fan_out=fan_out,
                is_circular=is_circ,
            )
        )

    # Keep external nodes ordered deterministically
    ext_nodes = [external_nodes_map[k] for k in sorted(external_nodes_map.keys())]
    graph_data = DependencyGraphData(
        nodes=file_nodes + ext_nodes,
        edges=graph_edges,
        strongly_connected_components=sccs,
        circular_dependency_groups=circular_groups,
    )
    return graph_data, metrics_list
