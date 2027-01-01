# Configuration

`src/main/resources/application.yml` is the runtime config.

- The server port is 9080. The MongoDB database is `SOMDB`.
- `som.web-security.enabled` selects `WebSecurityConfig` when true and `DevSecurityConfig` when false. The checked-in value is false. When security is on, `/api/v1/**` requires `ROLE_somplayer`, `ROLE_game-master`, or `ROLE_somadmin`. Leave that filter chain as it is.
- Agent memory retention is handled by som-knowledge-machine KM; this application has no memory retention setting.
- Leave the files in `src/main/resources/templates` unchanged unless the user asks.
