# Claude Code plugins

`.claude/settings.json` in this repo declares the marketplaces and enables the
plugins below, so anyone who opens the project in Claude Code gets the same set
without installing anything by hand. Claude Code fetches each marketplace on
first use.

| Plugin | Marketplace | Source | What it does |
| --- | --- | --- | --- |
| `ponytail` | `ponytail` | [DietrichGebert/ponytail](https://github.com/DietrichGebert/ponytail) | Forces the smallest solution that works. YAGNI, standard library first, one line over fifty. |
| `graphify` | `pleaseai` | [pleaseai/claude-code-plugins](https://github.com/pleaseai/claude-code-plugins) | Turns the repo into a queryable knowledge graph so architecture questions become graph queries. |
| `rtk` | `pleaseai` | [pleaseai/claude-code-plugins](https://github.com/pleaseai/claude-code-plugins) | Compresses Bash tool output before it reaches the context window. |
| `ui-ux-pro-max` | `ui-ux-pro-max-skill` | [nextlevelbuilder/ui-ux-pro-max-skill](https://github.com/nextlevelbuilder/ui-ux-pro-max-skill) | Design intelligence: style, palette, typography, chart and UX guideline databases for React and other stacks. |

## Context cost

Always-on cost is the context each plugin adds to every session. On-invoke cost
is paid only when a skill actually fires.

| Plugin | Always-on |
| --- | --- |
| `ponytail` | ~983 tok |
| `ui-ux-pro-max` | ~1,065 tok |
| `rtk` | ~134 tok |
| `graphify` | ~116 tok |
| Total | ~2,300 tok |

Run `claude plugin details <name>` for the per-skill breakdown.

## Managing them

```bash
claude plugin list                        # show what is enabled
claude plugin details ponytail            # component inventory and token cost
claude plugin update ponytail@ponytail    # pull a newer version
claude plugin disable rtk@pleaseai        # turn one off for this session
```

To drop a plugin permanently, remove its entry from `enabledPlugins` in
`.claude/settings.json` and commit.

## Notes

`rtk` downloads a pinned RTK binary into the plugin data directory on first
session start, roughly 5 MB. `graphify` installs the `graphifyy` CLI on first
use via `uv` or `pip`. Both need outbound network access the first time they run.
