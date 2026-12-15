# Security Architecture — NEXUSGRID

## Identity & tokens

- Keycloak 26 realm `nexusgrid` (export: `infrastructure/keycloak/nexusgrid-realm.json`)
  auto-imports on container start.
- Clients: public OIDC client `nexusgrid-dashboard` (console login) and confidential client
  `nexusgrid-services` for machine flows.
- JWT access tokens; realm roles (`ADMIN`, `OPERATOR`, `CUSTOMER`) are mapped by each
  resource server into Spring authorities (`ROLE_<NAME>`) via the
  `realm_access.roles` claim converter.

## Enforcement points

| Layer | Control |
|---|---|
| Gateway | JWT signature/issuer validation (reactive resource server), per-route circuit breakers, Redis rate limiting, correlation-ID injection |
| Services | Servlet resource servers validating the same issuer; stateless sessions; CSRF disabled (token-only API) |
| Methods | `@PreAuthorize` role guards on every mutating/reading endpoint (see docs/API.md matrices) |
| Validation | Bean Validation DTOs (`@NotBlank`, `@DecimalMin`, `@Max`…), global exception handlers returning uniform JSON |

Local development: compose sets `SECURITY_DISABLED=true` so demos work without tokens;
each service's `nexusgrid.security.disabled` flag flips enforcement on for full-stack
verification (unit/security context tests run with it disabled).

## RBAC matrix

| Capability | CUSTOMER | OPERATOR | ADMIN |
|---|---|---|---|
| Create order / simulate payment | ✔ | ✔ | ✔ |
| Read own/any orders, inventory lookups | ✔ | ✔ | ✔ |
| List all orders, stats, notifications | ✖ | ✔ | ✔ |
| Adjust inventory stock | ✖ | ✔ | ✔ |
| Seed inventory | ✖ | ✖ | ✔ |

## Secrets management

- No real secrets are committed. `.env.example` and
  `infrastructure/kubernetes/secret.example.yaml` are templates; production values come from
  your secret manager / sealed secrets.
- Compose development credentials are intentionally weak and rotate-ready.
- CI never handles push credentials: image builds are un-pushed builds scanned with Trivy;
  release artifacts publish through the workflow's scoped `GITHUB_TOKEN` only.

## Supply-chain checks

CI runs OWASP Dependency-Check (report gate) and Trivy scans of images and IaC.
Findings land as workflow artifacts (`dependency-check-report`, scan summaries) for triage.

## Audit trail

Every request/response cycle emits structured JSON logs containing service, level,
`traceId`/`spanId`, correlation propagation and idempotency replay outcomes
(`replayed=true` events), forming the technical audit spine; customer-visible actions
(order create, stock adjust, payment simulate) are additionally counted in dedicated
Prometheus counters for anomaly detection.
