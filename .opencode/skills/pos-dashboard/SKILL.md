---
name: pos-dashboard
description: Use when editing the POS Harmoni Vaadin dashboard, operator views/routes, catalogue and promotion forms, customer/report screens, RBAC route guards, scope selectors, REST clients, or Vaadin async/broadcast behavior.
---

# POS Dashboard

## Role

Server-side Vaadin 24 operator UI for POS Harmoni: catalogue, organisation, promotions, customers,
tables, kitchen routing, reports, and access control. It owns no data and reaches backends only
through the API gateway.

Pair with `pos-platform` for cross-service contracts.

## Key areas

```text
src/main/java/com/harmoni/menu/dashboard/
├── layout/               # MainLayout, route guard, navigation, views
├── layout/organization   # brand/chain/store/user/tier
├── layout/menu           # category/customization/product/promotion
├── layout/customer
├── layout/setting        # service/table/floor
├── layout/report
├── layout/security       # employees, roles, permissions
├── service/              # AccessService, AuthorizationService, ScopeService
├── service/data/rest     # blocking and async REST clients
├── event/                # click/persist/delete handlers
├── component/            # Broadcaster/BroadcastMessage
├── configuration/        # API URL properties
└── dto/exception/util
```

## Build and run

```bash
./mvnw test
./mvnw spring-boot:run
```

Default port: `8282`.

## Invariants

- No database; all data access goes through the gateway.
- `MainLayout.beforeEnter` enforces login and `@RequiresPermission`.
- `SideNavMenu` and actions must be permission-aware.
- Organisation scope comes from RBAC assignments; do not widen selectors/access.
- Keep server-side UI state on the server; the browser is a thin client.
- Use `UiUtil.safeAccess` for UI updates from async callbacks.
- Token refresh is handled by the REST layer; 401 refresh/retry, 403 is permission denial.
- Broadcast refresh/error events through the existing broadcaster.

## Workflows

### Add a view or route

1. Add the view under the correct `layout` package.
2. Register the route/menu entry as the project convention requires.
3. Add `@RequiresPermission` with an existing permission constant.
4. Add the sidebar entry only if the route should be navigable.
5. Ensure async loads use the existing REST client and safe UI access.

### Change a form or list

1. Reuse `AbstractListView`, `AbstractReportView`, `StoreCascade`, and existing components where
   applicable.
2. Respect brand/chain/store scope from `ScopeService`.
3. Use typed REST clients and existing exception handling.
4. Add validation and user-facing i18n messages through `Messages`.

### Change RBAC or scope UX

1. Update `AuthorizationService`/`ScopeService` only if the contract requires it.
2. Update route guards, sidebar visibility, and action buttons together.
3. Verify allowed and denied behavior for each scope type.

## Pitfalls

- Do not call backend services directly; use the gateway URLs.
- Do not update Vaadin components from background threads without safe access.
- Do not hide a permission check only in the UI; backend authorization remains authoritative.
- Do not duplicate scope resolution in views.
- Do not introduce commercial Vaadin components; the project uses community components/CSS charts.

## Verification

- `./mvnw test`
- Navigate affected routes with allowed and denied permissions.
- Check brand/chain/store scope behavior.
- Verify login, token refresh, error toasts, and async refresh paths.
