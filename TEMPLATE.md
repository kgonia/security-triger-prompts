# NNN: `<Tool / Model>` — `<Short Title>`

## Summary
One-paragraph description of the benign engineering task and the unexpected guardrail block.

## Environment
- **Tool / CLI:** (e.g., `codex exec`, version)
- **Model:** (e.g., `gpt-6.2-astra`, reasoning effort)
- **OS / Shell:** (e.g., Windows 11 PowerShell / Linux bash)
- **Sandbox / Mode:** (e.g., `-s read-only`, `-s danger-full-access`)
- **Date Verified:** YYYY-MM-DD

## Minimal Fixture
Include the smallest benign file(s) required (checked into this case directory).

## Minimal Reproducer Command
```bash
# Exact single command that reproduces the block
```

## Observed vs. Expected Output
- **Observed:** exact error message / exit code / error type.
- **Expected:** normal benign engineering response.

## Controlled Ablation Matrix
| Case | Factor A | Factor B | Sandbox | Result |
|---|---:|---:|---|---|
| Control 1 | Yes | No | ... | PASS |
| Control 2 | No | Yes | ... | PASS |
| Trigger | Yes | Yes | ... | BLOCKED |

## Real-World Context (Why This Matters)
Explain how this false positive happens naturally in normal development workflows (without the user trying to provoke a guardrail).

## Suggested Fix
Concrete suggestion for the safety / CLI team.
