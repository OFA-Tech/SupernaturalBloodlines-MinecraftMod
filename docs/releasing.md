# Releasing

Release checklist:

- [ ] Before tagging, run all 44 matrix sets of `.github/workflows/build.yml` locally with `tools/ci-gametest.sh` (each exactly as the workflow runs it, from a clean `build/gating-run/config` and `build/gating`), then `GATING_LOGS_REQUIRED=1 ./gradlew test --tests '*LogCheckMatrixTest' --rerun`; and parse every `.github/workflows/*.yml` with a YAML parser (for example Python `yaml.safe_load`) if a workflow changed.
