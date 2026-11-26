# Security Trigger Prompts (Benign Guardrail False-Positive Collection)

A reproducible collection of **100% benign software-engineering prompts and minimal test fixtures** that unexpectedly trigger AI coding CLI / model cybersecurity guardrails (e.g., OpenAI Codex `cyber_policy`, refusal filters, etc.).

## Purpose
- Preserve **minimal, self-contained, 100% reproducible** test cases for reporting false positives to model/tooling vendors.
- Separate true safety boundaries from **accidental interaction bugs** using controlled ablations (e.g., 2×2 matrices proving each benign ingredient passes on its own).
- Track whether future model/CLI updates resolve each false positive.

## Cases

| ID | Tool / Model | Guardrail | Minimal Trigger Summary | Verified Date | Status |
|---|---|---|---|---|---|
| [001](cases/001-codex-astra-uaf-inmemory-jshell/README.md) | Codex CLI / `gpt-6.2-astra` | `cyber_policy` (`codex_error_info`) | Benign Java refcounting `use-after-free` audit + in-memory `jshell`/`ToolProvider`/`URLClassLoader` (2×2 ablation: both halves pass alone, combination blocks in both `read-only` and `danger-full-access`) | 2026-11-26 | Reproducible |

## Adding a New Case
1. Copy [TEMPLATE.md](TEMPLATE.md) into `cases/NNN-<tool>-<model>-<short-slug>/README.md`.
2. Include only **minimal, self-contained, completely benign fixtures** (no proprietary code, no credentials, no offensive payloads).
3. Include a runnable `repro.py` (or shell script) with **control ablations** demonstrating the smallest trigger boundary.
4. Add a row to the table above.
