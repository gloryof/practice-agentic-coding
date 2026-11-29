# API・認証連携設計

## 目的
Next.js BFFとSpring Boot APIの信頼境界、認証セッション、API契約、エラー、トレースの実装規則を定義する。

## 適用範囲
- 本文書は`frontend/`からSpring Boot APIへ接続するすべての処理に適用する。
- Spring Boot APIの既存Bearer認証契約は維持する。
- ブラウザからSpring Boot APIへの直接接続とCORSは対象外とする。

## 信頼境界
| 境界 | 信頼する情報 | 信頼しない情報 |
|---|---|---|
| ブラウザからBFF | なし | Cookie、フォーム、URL、ヘッダー、Server Action入力 |
| BFF内部 | 検証済み設定とセッションストアから取得した値 | Client Componentsから渡された認証・認可情報 |
| BFFからSpring Boot API | BFFが生成した`Authorization` | 上流から未検証で転送されたヘッダー |
| Spring Boot API | API自身が検証したBearerと認可結果 | BFFの画面状態や利用者IDの申告 |

## 認証フロー
### 利用登録
1. ブラウザはメールアドレスとパスワードをServer Actionへ送信する。
2. Server Actionは入力を検証し、Spring Boot APIの利用登録APIを呼び出す。
3. BFFは登録結果を実行時検証し、成功時は資格情報をURLへ含めずログイン画面へ遷移する。
4. 入力エラー、メールアドレス重複、一時障害を安全な画面状態へ変換し、パスワードだけを画面から消去する。

### ログイン
1. ブラウザはメールアドレスとパスワードをServer Actionへ送信する。
2. Server Actionは入力を検証し、Spring Boot APIのログインAPIを呼び出す。
3. BFFは返却された`access_token`、`token_type`、`expires_in_seconds`を検証する。
4. BFFは暗号学的に安全なランダム値でセッションIDを生成する。
5. BFFセッションストアへ、セッションID、Bearerアクセストークン、絶対失効日時を保存する。
6. ブラウザへセッションIDだけをCookieで返す。  
   Bearerアクセストークンは返さない。

### 認証済みAPI呼び出し
1. BFFはCookieのセッションIDを受け取る。
2. BFFはセッションストアで存在と失効日時を検証する。
3. BFFは対応するBearerアクセストークンを`Authorization`ヘッダーへ設定する。
4. Spring Boot APIは既存の認証・認可規則でBearerを検証する。
5. BFFはAPI応答を画面用の成功値またはエラーへ変換する。

### 期限切れと不正セッション
- BFFセッションが存在しない、形式不正、または期限切れの場合は未認証として扱う。
- Spring Boot APIが認証失敗を返した場合、BFFは対応するセッションを削除しCookieを失効させる。
- 認証必須画面ではログイン導線を表示し、更新処理は成立させない。
- 認証失敗を自動再ログインや無制限リトライで隠さない。

### ログアウト
1. Server Actionは現在のBFFセッションを検証する。
2. BFFは現在のBearerを使用してSpring Boot APIのログアウトAPIを呼び出す。
3. API呼び出しの成功・失敗にかかわらず、BFFは現在のセッションを削除してCookieを失効させる。
4. ログアウトは現在のセッションだけを対象とする。

Spring Boot APIのログアウトAPIと現在Bearerだけの失効を実装済みである。  
BFFはAPI側失効に失敗した場合もローカルセッションとCookieの失効を完了し、失敗を秘密情報なしで記録する。

## セッション
### 抽象
初期実装では次の責務を持つ`BffSessionStore`インターフェースを定義する。

- セッションの作成
- セッションIDによる取得
- 現セッションの削除
- 失効済みセッションの削除

### 初期実装
- 練習用途では`InMemoryBffSessionStore`を使用してよい。
- セッションストアはBearerをサーバープロセス内だけに保持する。
- セッションIDは暗号学的に安全な乱数生成器による32バイト以上の値を、パディングなしのBase64urlで表現する。
- ログイン成功時に新しいセッションIDを発行し、既存のCookie値を引き継がない。
- プロセス再起動時のセッション消失は、練習用途の既知制約として扱う。
- 複数インスタンス、Serverless、デプロイ、または実利用へ移行する前に、Redisなどの共有ストア、保存時暗号化、可用性、失効処理を決定する。

### 有効期限
- BFFセッションは最長24時間とする。
- 絶対失効日時は、BFFの24時間上限とSpring Boot APIの`expires_in_seconds`から求めた日時の早い方とする。
- アクセスによる延長を行わない固定期限とする。
- タブを閉じても、またブラウザを再起動しても、固定期限またはログアウトまでセッションを維持する。

## Cookie
Cookie名は実装時に一つの定数として定義する。  
属性は次を必須とする。

| 属性 | 値 |
|---|---|
| `HttpOnly` | 有効 |
| `Secure` | HTTPS環境で有効。ローカルHTTPだけ明示的に無効化 |
| `SameSite` | `Strict` |
| `Path` | `/` |
| `Domain` | 指定しない |
| `Max-Age`または`Expires` | BFFセッションの絶対失効日時と一致 |

- Cookie値にはセッションIDだけを含め、Bearer、利用者ID、メールアドレス、権限を含めない。
- Cookieの作成、更新、削除はサーバー側だけで行う。
- Cookieをログ、エラー、トレース、URLへ含めない。

## CSRFとXSS
- Server ActionsはPOST、Next.jsのOriginとHostの照合、`SameSite=Strict`を組み合わせ、各操作で入力検証と認可を行う。
- 更新要求はBFF共通境界でも同一Originを必須とし、Originの欠落・空・`null`・不正形式・不一致を操作前に403で拒否する。
- 状態を変更するRoute Handlerを追加する場合は、Origin検証だけに依存せずSynchronizer Token PatternのCSRFトークンを実装する。
- GET、HEAD、OPTIONSで状態を変更しない。
- Client Componentsへ渡す値を最小化し、未信頼HTMLを直接描画しない。
- `MUST` [フロントエンド品質・非機能要件](../quality-and-nonfunctional-requirements.md)のnonce付きContent Security Policyとセキュリティヘッダーを適用し、インラインスクリプト、危険なHTML API、未承認の第三者scriptを追加しない。

## Spring Boot API契約
### 維持する契約
- ログインAPIはBFFへBearerアクセストークンと有効期間を返す。
- 検索と予約などの保護対象APIは`Authorization: Bearer <access-token>`を受け取る。
- APIが認証・認可の最終判断を行う。
- APIエラーは`code`、`message`、`details`、`trace_id`を返す。

### 追加する契約
- 現在のBearerを失効させる`POST /api/v1/auth/logout`を追加する。
- ログアウトは`Authorization: Bearer <access-token>`を必須とし、失効成功時は`204 No Content`、無効または期限切れのBearerには既存の認証エラー形式で`401 Unauthorized`を返す。
- ログイン、ログアウトには濫用対策を追加し、具体的なしきい値を実装TODOで決定する。

### CORS
- ブラウザはNext.jsとだけ通信するため、Spring Boot APIにフロントエンド向けCORS許可を追加しない。
- BFFからAPIへのサーバー間通信ではCORSを使用しない。
- 将来ブラウザからAPIへ直接接続する要件が生じた場合は、Origin、資格情報、Cookie、CSRFを新しい設計判断として再評価する。

## API型同期
- Spring Boot APIの動的OpenAPIを`OPENAPI_ENABLED=true`のローカルAPIから取得する。
- `openapi-typescript`でTypeScript型を生成し、サーバー専用APIクライアントから使用する。
- 生成物はコミットし、生成元と生成コマンドをファイルヘッダーまたは開発文書へ記録する。
- API契約の変更時はローカルで同じOpenAPIから再生成し、コミット済み生成物との差分を契約ドリフトとして検出する。
- OpenAPIから生成した型だけで実行時の安全性を保証せず、BFF境界と画面入力で必要な実行時検証を行う。
- BFF独自の画面向けDTOはSpring Boot APIのDTOをそのまま公開せず、機能単位の型と実行時スキーマで定義する。

## エラー変換
### Spring Boot APIエラー
- 安定した`code`を分岐に使用し、`message`を分岐条件にしない。
- `details`は同じエラー種別内の入力項目や理由の表示にだけ使用する。

### BFFエラー
BFFは少なくとも次へ分類する。

| 分類 | 利用者向け扱い |
|---|---|
| 入力エラー | 修正対象の項目を示す |
| 未認証・期限切れ | ログイン導線を示す |
| 業務エラー | APIの安定コードに対応する理由と次の操作を示す |
| タイムアウト・接続失敗 | 再試行可能な一時エラーとして示す |
| API契約不一致 | 一般的な障害表示を示す |
| BFF内部エラー | 内部情報を隠し、一般的な障害表示を示す |

- Spring Boot APIの内部URL、スタックトレース、Cookie、Bearer、設定値をブラウザへ返さない。
- 更新操作を自動再試行しない。  
  読み取りの再試行も、回数と対象エラーを明示した場合だけ許可する。

## ログ
- Server Actionの操作名、request ID、結果とBFF内のAPIログの対応付けは[フロントエンド品質・非機能要件](../quality-and-nonfunctional-requirements.md)に従う。
- ログには依存先と所要時間を記録してよい。
- Cookie、Bearer、パスワード、メールアドレス、API本文、`Set-Cookie`、`Authorization`をログへ記録しない。

### BFF実装の濫用制限
- 利用登録はRedis互換ストアの移動時間枠で全体30件/10分、同じメールアドレス5件/1時間に制限する。  
  上限と期間は`REGISTRATION_LIMIT_*`で変更できる。
- 有効な入力をAPIへ送る前に、両方の枠を原子的に判定する。  
  メール別キーは正規化メールアドレスのHMAC-SHA256とし、秘密鍵`REGISTRATION_LIMIT_HMAC_KEY`をサーバー専用設定に置く。
- `REGISTRATION_REDIS_URL`または秘密鍵の欠落・ストア障害時は登録を停止して再試行を案内する。  
  制限超過時は`rate_limited`と再試行秒数をAction結果へ返し、APIを呼び出さない。
- ローカルでは`docker compose -f compose.redis.yml up -d`で共有ストアを起動する。  
  単体テストはストアを差し替え、実ストア検証では独立した接続から上限を確認する。
- 未デプロイの単一BFFでは外部依存を追加せず、ログインとログアウトへ別々のプロセス内トークンバケットを適用する。
- 各バケットは20件の短時間バーストを許可し、毎秒10件を補充する（持続600件/分）。  
  制限状態はプロセス再起動で失われる。
- ログインの制限超過は`rate_limited`と再試行秒数だけをAction結果へ返し、Spring Boot APIを呼び出さない。
- ログアウトは制限超過時もBFFセッション削除とCookie失効を先に完了し、API側Bearer失効を省略した場合は構造化ログへ安全なエラー分類だけを記録する。
- 共有ストア、複数インスタンス、信頼できるエッジ単位の制限はデプロイ方針決定時に再評価する。

### BFF公開Origin
- `BFF_PUBLIC_ORIGIN`をサーバー専用設定として検証し、HTTPSのときだけCookieへ`Secure`を付与する。
- HTTPはlocalhostまたはloopbackのOriginだけを許可し、その他のHTTP Originは起動時に拒否する。

## 検証要件
- 登録、ログイン、ブラウザ再起動相当、認証済み検索、予約、ログアウト、期限切れをブラウザE2Eで検証する。
- Client Components、HTML、Cookie、Web Storage、ログにBearerが存在しないことを確認する。
- セッション固定化、Cookie改ざん、期限切れ、API認証失敗、CSRF、XSS出力の代表的な異常系を自動テストする。
- Spring Boot APIのログアウト後に同じBearerを再利用できないことをAPI E2Eで検証する。
- OpenAPI生成物のドリフト検査をAPI契約の変更時にローカルで実行する。
- BFF、セッションストア、APIの障害を注入し、ログとエラー分類から主要障害領域を10分以内に特定できることを確認する。

### 現在の実装範囲
- BFFの利用登録・ログイン・ログアウト・書誌予約Server Action、セッション、Cookie、APIクライアント、エラー変換、OpenAPI生成型、構造化ログ、ログイン・ログアウト濫用制限を実装済みである。
- 登録・ログイン画面と、ブラウザ再起動相当、期限切れ、ログアウト、CSRF、Cookie改ざん、Bearer非露出を確認する実APIブラウザE2Eを実装済みである。
- 認証済み検索、在庫表示、在庫取得障害からの再検索は実APIブラウザE2Eで確認する。  
  API認証失敗時のBFFセッション無効化とAPI応答に含まれるHTML文字列のエスケープは単体テストで確認する。  
  予約の成立、連打抑止、重複予約エラーを確認する実APIブラウザE2Eを実装済みである。

## 実装責務
- 品質ゲート、対応ブラウザ、性能、ログ、セキュリティヘッダー、依存関係は[フロントエンド品質・非機能要件](../quality-and-nonfunctional-requirements.md)を適用する。
- Next.js基盤、サーバー専用設定、セッションストアの土台は`task/todo/2026-07-20-07-scaffold-nextjs-bff-foundation.md`で実装する。
- BFF認証、Cookie、APIクライアント、Spring Boot APIのログアウト、型同期、エラー、ログ、認証E2Eは`task/todo/done/2026-07-20-08-implement-bff-auth-api-integration.md`で実装した。
- 登録・ログイン画面は`task/todo/done/2026-07-20-09-implement-frontend-registration-and-login.md`で実装した。
