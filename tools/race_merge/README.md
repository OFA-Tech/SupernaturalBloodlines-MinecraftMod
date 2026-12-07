# race_merge data

`build_merge_data.py <audit extraction folder> <output folder>` builds src/main/resources/data/supernaturalbloodlines/race_merge/*.json and the has_creative_flight tag file from the 2026-12-07 audit extraction (master.json, ex4.json, ex11.json, report_actions.py; not in the repo). The output is checked in and pinned by MergeTableTest; edit the script's tables (START_REMOVED, SKIP_MERGE, EXTRA_EDGES, EDGE_SKIP, the B files), re-run it into the resources folder, and run the tests.
