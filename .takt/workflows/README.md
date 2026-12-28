# TAKTワークフローの参照ファイル

各ワークフローのポリシーと参照情報が使うファイルを一覧にする。  
パスはリポジトリルートを基準に記載する。

## policy

| 参照名 | 参照先 | 使用ワークフロー |
|---|---|---|
| `adaptor-scope` | `.takt/workflows/adaptor-implementation/scope.md` | `adaptor-implementation` |
| `api-architecture` | `api/docs/architecture.md` | `user-story-creation`, `adaptor-implementation`, `server-design-policy-change` |
| `api-operational-guidelines` | `api/docs/operational-nonfunctional-guidelines.md` | `user-story-creation`, `adaptor-implementation`, `server-design-policy-change` |
| `api-rules` | `api/AGENTS.md` | `domain-model-implementation`, `adaptor-implementation`, `server-design-policy-change` |
| `backend` | `api/docs/backend-guidelines.md` | `domain-model-implementation`, `adaptor-implementation`, `server-design-policy-change` |
| `domain-exploration` | `product/domain-context/README.md` | `domain-model-implementation`, `user-story-creation`, `adaptor-implementation`, `front-design-policy-change` |
| `front-design-policy-scope` | `.takt/workflows/front-design-policy-change/scope.md` | `front-design-policy-change` |
| `frontend-bff-architecture` | `frontend/docs/bff/architecture.md` | `front-design-policy-change` |
| `frontend-design-system` | `frontend/docs/design-system.md` | `front-design-policy-change` |
| `frontend-guidelines` | `frontend/docs/frontend-guidelines.md` | `front-design-policy-change` |
| `frontend-quality` | `frontend/docs/quality-and-nonfunctional-requirements.md` | `front-design-policy-change` |
| `frontend-rules` | `frontend/AGENTS.md` | `front-design-policy-change` |
| `frontend-state-management` | `frontend/docs/state-and-event-management.md` | `front-design-policy-change` |
| `operational-baseline` | `product/operational-nonfunctional-baseline.md` | `user-story-creation`, `adaptor-implementation`, `server-design-policy-change`, `front-design-policy-change` |
| `repository-rules` | `AGENTS.md` | `domain-model-implementation`, `user-story-creation`, `adaptor-implementation`, `server-design-policy-change`, `front-design-policy-change` |
| `server-design-policy-scope` | `.takt/workflows/server-design-policy-change/scope.md` | `server-design-policy-change` |
| `specification-update` | `agents/rules/specification-update-rules.md` | `domain-model-implementation`, `user-story-creation`, `front-design-policy-change` |
| `todo-tracking` | `task/todo/README.md` | `domain-model-implementation`, `user-story-creation`, `adaptor-implementation`, `server-design-policy-change`, `front-design-policy-change` |
| `ubiquitous-language` | `product/ubiquitous/governance.md` | `user-story-creation` |

## knowledge

| 参照名 | 参照先 | 使用ワークフロー |
|---|---|---|
| `adaptor-dba-review-checklist` | `.takt/workflows/adaptor-implementation/adaptor-dba-review/review-checklist.md` | `adaptor-implementation`, `server-design-policy-change` |
| `adaptor-security-review-checklist` | `.takt/workflows/adaptor-implementation/adaptor-security-review/review-checklist.md` | `adaptor-implementation`, `server-design-policy-change`, `front-design-policy-change` |
| `adaptor-server-review-checklist` | `.takt/workflows/adaptor-implementation/adaptor-server-review/review-checklist.md` | `adaptor-implementation`, `server-design-policy-change`, `front-design-policy-change` |
| `design-policy-qa-checklist` | `.takt/workflows/server-design-policy-change/qa-review/review-checklist.md` | `server-design-policy-change`, `front-design-policy-change` |
| `existing-story-index` | `task/user-stories/index.md` | `user-story-creation` |
| `product-foundation` | `product/product-foundation.md` | `user-story-creation`, `front-design-policy-change` |
| `security-review-checklist` | `.takt/workflows/user-story-creation/user-story-security-review/review-checklist.md` | `user-story-creation` |
| `security-review-template` | `.takt/workflows/user-story-creation/user-story-security-review/proposal-template.md` | `user-story-creation` |
| `server-review-checklist` | `.takt/workflows/user-story-creation/user-story-server-review/review-checklist.md` | `user-story-creation` |
| `server-review-template` | `.takt/workflows/user-story-creation/user-story-server-review/proposal-template.md` | `user-story-creation` |
| `ubiquitous-terms` | `product/ubiquitous/terms.md` | `user-story-creation` |
