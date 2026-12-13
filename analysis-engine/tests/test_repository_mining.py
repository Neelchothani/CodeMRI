from datetime import datetime, timezone
from pathlib import Path

from git import Actor, Repo

from app.modules.repository_mining import mine_repository_history


def test_mining_extracts_commits_contributors_and_co_changes(tmp_path: Path) -> None:
    repo_dir = tmp_path / "repo"
    repo_dir.mkdir()
    repo = Repo.init(repo_dir)

    alice = Actor("Alice", "alice@example.com")
    bob = Actor("Bob", "bob@example.com")
    t1 = datetime(2026, 12, 1, 10, 0, tzinfo=timezone.utc)
    t2 = datetime(2026, 12, 2, 11, 0, tzinfo=timezone.utc)
    t3 = datetime(2026, 12, 3, 12, 0, tzinfo=timezone.utc)

    # Commit 1: Alice modifies a.py & b.py
    (repo_dir / "a.py").write_text("def a():\n    return 1\n", encoding="utf-8")
    (repo_dir / "b.py").write_text("def b():\n    return 2\n", encoding="utf-8")
    repo.index.add(["a.py", "b.py"])
    repo.index.commit("feat: add a and b", author=alice, committer=alice, author_date=t1, commit_date=t1)

    # Commit 2: Bob modifies a.py, b.py & c.py
    (repo_dir / "a.py").write_text("def a():\n    return 10\n", encoding="utf-8")
    (repo_dir / "b.py").write_text("def b():\n    return 20\n", encoding="utf-8")
    (repo_dir / "c.py").write_text("def c():\n    return 30\n", encoding="utf-8")
    repo.index.add(["a.py", "b.py", "c.py"])
    repo.index.commit("fix: update a, b, c", author=bob, committer=bob, author_date=t2, commit_date=t2)

    # Commit 3: Alice modifies a.py & b.py again
    (repo_dir / "a.py").write_text("def a():\n    return 100\n", encoding="utf-8")
    (repo_dir / "b.py").write_text("def b():\n    return 200\n", encoding="utf-8")
    repo.index.add(["a.py", "b.py"])
    repo.index.commit("refactor: align a and b", author=alice, committer=alice, author_date=t3, commit_date=t3)
    repo.close()

    output = mine_repository_history(repo_dir, history_depth=50)

    assert output.summary.total_commits_analysed == 3
    assert output.summary.unique_contributors == 2
    assert output.summary.is_shallow_history is False

    # Contributors sorted by commit count descending
    assert output.contributors[0].name == "Alice"
    assert output.contributors[0].commit_count == 2
    assert output.contributors[1].name == "Bob"
    assert output.contributors[1].commit_count == 1

    # Most frequently modified files
    freq_map = {f.file_path: f.change_count for f in output.most_frequently_modified_files}
    assert freq_map["a.py"] == 3
    assert freq_map["b.py"] == 3
    assert freq_map["c.py"] == 1

    # Co-change pair (a.py, b.py) appeared in all 3 commits
    pair_map = {(p.file_a, p.file_b): p for p in output.co_change_relationships}
    assert pair_map[("a.py", "b.py")].co_change_count == 3
    assert pair_map[("a.py", "b.py")].first_seen_at == t1
    assert pair_map[("a.py", "b.py")].last_seen_at == t3
    assert pair_map[("a.py", "c.py")].co_change_count == 1


def test_mining_fetches_deeper_history_from_shallow_clone(tmp_path: Path) -> None:
    origin_dir = tmp_path / "origin"
    origin_dir.mkdir()
    origin = Repo.init(origin_dir)
    actor = Actor("Dev", "dev@example.com")
    for idx in range(1, 5):
        (origin_dir / "file.py").write_text(f"v = {idx}\n", encoding="utf-8")
        origin.index.add(["file.py"])
        origin.index.commit(f"commit {idx}", author=actor, committer=actor)
    origin.close()

    shallow_dir = tmp_path / "shallow"
    cloned = Repo.clone_from(origin_dir.as_uri(), str(shallow_dir), depth=1)
    cloned.close()

    # Requesting depth=10 should deepen shallow clone from local origin cleanly
    output = mine_repository_history(shallow_dir, history_depth=10)
    assert output.summary.total_commits_analysed == 4
