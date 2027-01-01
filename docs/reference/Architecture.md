# Architecture

Direct subpackages of `org.springy.som.modulith` are the modules. `SomServerApplication` is the only type in the base package. It carries `@EnableAsync`, `@EnableScheduling`, `@Modulithic`, and `@SpringBootApplication`.

| Module | Boundary | Responsibility |
| --- | --- | --- |
| `domain` | `@ApplicationModule(type = CLOSED)` | World content. Capabilities stay nested subpackages. |
| `config` | default closed; types sit in the base package | Security and property beans. |
| `exception` | default closed; types sit in the base package | Shared API exceptions and `BaseApiExceptionHandler`. |
| `web` | default closed; types sit in the base package | Shared HTTP types, including `DeleteAllResponse`. |
| `prompt` | `allowedDependencies = "exception"` | Agent prompts. |
| `agents` | `allowedDependencies = "exception"` | Agent registry documents. |
| `regex` | `allowedDependencies = "exception"` | Agent output-grammar variants. |

`domain` capabilities are `area`, `character`, `clazz`, `command`, `game`, `item`, `mobile`, `note`, `player`, `race`, `reset`, `room`, `shop`, `skill`, `special`, and `spell`. Each capability has an `api` package and an `internal` package. `DomainGuards` and `ServiceGuards` stay in the `domain` package. Do not promote a capability to its own module.

`prompt`, `agents`, and `regex` use that same `api` / `internal` split. Each `api` package is `@NamedInterface("api")`. Those modules do not depend on `domain`, `config`, `web`, or each other.

Controllers are `@RestController` mappings under `/api/v1` that produce JSON. Domain controllers follow `AreaController`. The agent resources are:

| Resource | Methods | Collection |
| --- | --- | --- |
| prompt | `GET /api/v1/agent-prompts`, `GET` and `PUT /api/v1/agent-prompts/{name}` | `AgentPrompts` |
| agents | `GET /api/v1/agents`, `GET` and `PUT /api/v1/agents/{name}` | `Agents` |
| regex | `GET /api/v1/agent-regex?deployment=`, `POST /api/v1/agent-regex` | `Regex` |

`GET /api/v1/agent-regex?deployment=` returns one snapshot for that deployment: `schemaVersion` 1, `contractVersion` 1, the snapshot `revision`, and every `active` document. The body is not paged. A deployment with no snapshot is revision `0` and an empty document list. `POST /api/v1/agent-regex` submits one variant. `Idempotency-Key` and `If-Match` (the snapshot revision last read) are required. The body uses camelCase and the version 1 extraction catalog: `schemaVersion` and `contractVersion` are both `1`, the name and category must match a catalog contract, contexts are a nonempty subset of that contract, and `captureContract` must match it exactly. Flags are `IGNORECASE`, `MULTILINE`, `DOTALL`, and `ASCII`. Status is `candidate`, `active`, `rejected`, or `retired`. A pattern is nonblank and at most 4,096 characters. The server checks that metadata and does not compile the pattern. A stored revision's pattern and captures are immutable. `candidate` may become `active`, `rejected`, or `retired`; `active` may become `retired`. Publishing `active` retires the other active revision of that deployment, name, and variant and increments the snapshot revision. Only `active` documents are in the snapshot. `prompt`, `command_name`, and `exit_header` are required at login by the caller; a partial snapshot is still returned. Snapshot and idempotency rows are stored in `RegexSnapshots` and `RegexSubmissions`.

Agent memory and knowledge are handled by som-knowledge-machine KM. The former `memory` and `knowledge` modules and their `/api/v1/agent-memory` and `/api/v1/agent-knowledge` routes have been removed; this application no longer accesses the dropped `Memories` and `AgentKnowledge` collections. Prompts and agents have no expiration and no delete route. Application events published here stay in this process. Document templates are `src/main/resources/templates`.
