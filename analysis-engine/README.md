# CodeMRI Analysis Engine

Python 3 + FastAPI service responsible for source-code analysis, repository mining, dependency extraction, technical debt scoring, evolution modeling, and ML-driven change-impact prediction.

## Local Setup

```bash
cd analysis-engine
python -m venv .venv
# Windows PowerShell:
.venv\Scripts\Activate.ps1
# macOS/Linux:
# source .venv/bin/activate

pip install -r requirements.txt
uvicorn app.main:app --reload --port 8000
```

## Run Tests

```bash
pytest
```
