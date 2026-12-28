# TAKTワークフローの参照ファイル

各ワークフローのポリシーと参照情報が使うファイルを一覧にする。  
パスはリポジトリルートを基準に記載する。

## policy

| 参照名 | 参照先 | 使用ワークフロー |
|---|---|---|
| `adaptor-scope` | `.takt/workflows/adaptor-implementation/scope.md` | `adaptor-implementation` |
| `api-architecture` | `api/docs/architecture.md` | `user-story-creation`, `adaptor-implementation` |
| `api-operational-guidelines` | `api/docs/operational-nonfunctional-guidelines.md` | `user-story-creation`, `adaptor-implementation` |
| `api-rules` | `api/AGENTS.md` | `domain-model-implementation`, `adaptor-implementation` |
| `backend` | `api/docs/backend-guidelines.md` | `domain-model-implementation`, `adaptor-implementation` |
| `domain-exploration` | `product/domain-context/README.md` | `domain-model-implementation`, `user-story-creation`, `adaptor-implementation` |
| `operational-baseline` | `product/operational-nonfunctional-baseline.md` | `user-story-creation`, `adaptor-implementation` |
| `repository-rules` | `AGENTS.md` | `domain-model-implementation`, `user-story-creation`, `adaptor-implementation` |
| `specification-update` | `agents/rules/specification-update-rules.md` | `domain-model-implementation`, `user-story-creation` |
| `todo-tracking` | `task/todo/README.md` | `domain-model-implementation`, `user-story-creation`, `adaptor-implementation` |
| `ubiquitous-language` | `product/ubiquitous/governance.md` | `user-story-creation` |

## knowledge

| 参照名 | 参照先 | 使用ワークフロー |
|---|---|---|
| `adaptor-dba-review-checklist` | `.takt/workflows/adaptor-implementation/adaptor-dba-review/review-checklist.md` | `adaptor-implementation` |
| `adaptor-security-review-checklist` | `.takt/workflows/adaptor-implementation/adaptor-security-review/review-checklist.md` | `adaptor-implementation` |
| `adaptor-server-review-checklist` | `.takt/workflows/adaptor-implementation/adaptor-server-review/review-checklist.md` | `adaptor-implementation` |
| `existing-story-index` | `task/user-stories/index.md` | `user-story-creation` |
| `product-foundation` | `product/product-foundation.md` | `user-story-creation` |
| `security-review-checklist` | `.takt/workflows/user-story-creation/user-story-security-review/review-checklist.md` | `user-story-creation` |
| `security-review-template` | `.takt/workflows/user-story-creation/user-story-security-review/proposal-template.md` | `user-story-creation` |
| `server-review-checklist` | `.takt/workflows/user-story-creation/user-story-server-review/review-checklist.md` | `user-story-creation` |
| `server-review-template` | `.takt/workflows/user-story-creation/user-story-server-review/proposal-template.md` | `user-story-creation` |
| `ubiquitous-terms` | `product/ubiquitous/terms.md` | `user-story-creation` |
