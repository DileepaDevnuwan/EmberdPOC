
---

## 10. Errors and troubleshooting

| Status | Meaning | What to check |
| --- | --- | --- |
| `401` from your route | `currentUser` returned `null` | Is the user signed in? Does the bridge send cookies (`credentials: 'same-origin'`)? |
| `401` from Dashboard | Token problem | Client id and secret, Dashboard URL. The library already renews and retries once. |
| `403` "Your role does not allow this action (X)" | Capability X is missing | Add X to `capabilities` in `DashboardUser`. Remember `Viewer` for reads. |
| `403` "You do not have access to this dashboard / dataset" | No grant | Grant it on the Access page (6.6). Check the role name spelling and case. |
| `403` licence message | The licence does not include the feature | Ask OSOS. |
| `400` `UnknownModule` | `X-Dashboard-Module` is not a seeded module | Seed modules (`PUT /modules`) or fix `window.ososModule`. |
| `400` with `errors` | Validation | Show the message to the user. |
| `502` "Dashboard service is not reachable" | Your back end cannot reach Dashboard.Web | `base-url`, network, firewall. |
| Export download is an empty or broken file | The bridge parsed the file as JSON | Keep the `/download` rule in the bridge (3.2). |
| A screen shows no styles in a dialog | Styles not loaded | Load `styles.css` before `main.js`; serve `media/` and `assets/`. |

## 11. Checklist

- [ ] Dependency `om.osos:osos-dashboard-host:1.2.0` added; `base-url`, `client-id`, `client-secret` come from environment or a secret store.
- [ ] `OsosDashboardUserProvider` returns the real user id, role names, capabilities and tenant id.
- [ ] `/osos-dashboard/api/**` requires login.
- [ ] `@osos/dashboard-js` files are served; `styles.css` and `main.js` are on the Dashboard pages.
- [ ] The bridge is on every Dashboard page and keeps the `/download` and empty-body rules.
- [ ] Your list pages: Insight Hub, Dashboards, Datasets, Data connections, Filters, Hierarchies, Access.
- [ ] Your endpoint returns your roles and users for the Access and Data connections pages, with the same ids as in `DashboardUser`.
- [ ] Tested: a viewer with role `Sales` sees only dashboards granted to `Sales`, and a user of another tenant sees none of them.

## 12. More

- Library README (all properties, Option A, method reference): `README.md` in the library.
- Full endpoint catalog with request and response bodies: `catalog/ENDPOINTS.md`.
- Sample Spring Boot app: `sample-app/`.
- Questions: the OSOS Dashboard team.
