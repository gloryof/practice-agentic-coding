# ZAPの応答ヘッダー・エラー・過去の能動検査候補を評価して修正する

ZAPでヘッダー不足と情報露出の候補が再現している。  
過去のHigh候補も含めて応答ごとに評価し、修正と再検査を行う。

## ステータス
- Status: Done
- Updated: 2026-11-29 - CodexのDaybreak制限により、管理者の指示でDoneとして終了
- 終了判断: 未完了事項の解消や追加検証の成功を示すものではなく、本文に記録した残課題と外部公開・実利用のブロックを維持する
- Updated: 2026-11-29 - 40018・30001を再現し、Action解析エラー・API未到達・BFFの正常継続を根拠に評価
- Updated: 2026-11-29 - 情報露出候補10023・90022を旧版と現在版で比較し、汎用500への一致とOrigin対策後の解消を確認
- Updated: 2026-11-29 - HTTP起動入口を追加し、早期308のヘッダー不足を実HTTP・3ブラウザ・dynamicで再確認
- Updated: 2026-11-29 - 資産・エラー応答向けCSPとTomcat共通ヘッダー処理を追加し、早期リダイレクトの制約を特定
- Updated: 2026-11-29 - 全更新操作のOrigin対照検査を追加し、Chromium・Firefox・WebKitで成功
- Updated: 2026-11-29 - X-Powered-By無効化、固定ヘッダーの共通設定、Origin欠落・不正値の403拒否を実装し、フロント品質ゲート成功
- Updated: 2026-11-23 - 初回セキュリティレビューから分離
- Updated: 2026-11-23 - 管理者指定で2026-10-11の関連TODOの10として管理
- 担当: リポジトリ管理者
- 優先度: 高
- 対応期限・再確認日: 2026-11-30
- 緩和策: 合成データによるローカル検証に限定し、未信頼ネットワークへ公開しない
- リリース判断: 過去のHigh候補を誤検知と確定しておらず、外部公開・実利用をブロックする

## 背景

Next.js 16.4.5への更新後も、未認証・認証済みのBFF/API全4区分を完走し、次の候補が残った。  
件数はURL変形や再試行を含み、独立した脆弱性数ではない。

| ルールID | 評価対象 | 初回評価 |
|---|---|---|
| 10021 | nosniff不足 | BFF変形パスとAPIの一部応答で再現し、エラー経路を含めたヘッダー確認が必要 |
| 10023・90022 | デバッグ・アプリエラーの情報露出 | 登録応答で候補があり、本文の根拠を非公開で確認する必要がある |
| 10037 | X-Powered-By | BFFでフレームワーク識別情報を返すLowの情報露出 |
| 10038 | CSP不足 | BFFの変形パスで再現し、通常画面のCSP検査成功だけでは除外できない |
| 10202 | CSRFトークン不在 | Server ActionsのOrigin照合とStrict Cookieを利用し、通常フォームの不正Origin拒否を確認済み |

## 課題

CSRFトークン不在という検出だけでは既存の代替統制の破綻を示さないが、Origin欠落・異常系・全操作への適用確認は残る。  
通常画面以外のCSP・nosniff不足やエラー本文の候補は、応答単位の影響を評価する必要がある。

子タスク04の途中設定で出た`40018`のHigh候補と`30001`のMedium候補は、署名済みActionメタデータの変形を含んでいた。  
最終設定では署名メタデータを変形せず、同じ候補は再現しなかった。  
今回、別の再現用検査で同じ2ルールの候補を再現し、後述のAPI到達・再送・BFFの正常継続を根拠に評価した。  
当時の個別通信は保存されておらず、過去の全要求との同一性までは保証しない。

## 完了条件

- 候補ごとの影響、攻撃条件、誤検知判断の根拠がある。
- 実際の漏洩と防御不足が修正され、残す候補には期限付きの明示的なリスク対応がある。
- 過去のHigh候補の扱いが根拠付きで確定している。

## 実装方法案

- [ZAP公式のルール一覧](https://www.zaproxy.org/docs/alerts/)で意味を照合する。
- 必要な応答だけを非公開の一時領域で確認し、資格情報と生の通信本文をGitや共有出力へ保存しない。
- `poweredByHeader`の無効化、変形パス・エラー経路のヘッダー、登録エラー表示を確認する。
- 過去の能動検査は合成データ環境で要求を直列に再現し、SQL実行結果と時間差の再現性を調べる。
- 単体・ブラウザE2EとZAPで再確認し、候補が残る間は終了コード`1`を維持する。

## 2026-11-29の途中経過

Next.jsの固定ヘッダー設定とProxyのOrigin検証を追加した。  
prefetchヘッダーによるProxy除外を取り除き、更新要求のOrigin欠落・不正値を403で拒否する。  
フロント品質ゲートは成功した（`work/logs/frontend/check.log`）。

dynamic、CSPのエラー経路、情報露出候補、過去の40018・30001の再現調査は未完了である。  
リスク受容と外部公開ブロックの解除は行わず、TODOを継続する。

### Origin検証の追加確認

登録・ログイン・ログアウト・予約の署名済みAction情報を維持し、Originだけを変える対照検査を追加した。  
欠落・空・`null`・不正形式・別ホスト・scheme違い・port違いは403となり、Cookieを変更しない。  
prefetch指定と偽の転送Hostでも拒否することを確認した。  
拒否後に登録と予約が成功し、ログイン前の未認証状態とログアウト拒否後の認証状態を維持する。  
同一Originでは全4操作が成功し、3ブラウザの対照検査はすべて成功した。

既存の認証・予約フローも3ブラウザで計6件成功した。  
フロント品質ゲートと文書検査は成功し、検査専用環境のmigration・seed・API healthを確認して所有資源を片付けた。  
レンダリング境界、機能境界、秘密情報、対応ブラウザの規則を確認し、本変更はE2Eと実行設定・記録に限定した。

検査専用環境を起動した状態で`frontend/`から`node node_modules/@playwright/test/cli.js test --config=playwright.csrf.config.ts`を実行する。  
この設定は検査環境を起動・停止せず、通常フローの認証・予約検査も3ブラウザで実行する。  
署名済みAction情報は実画面のSSR応答から取得し、共有出力やGitへ保存しない。

JavaScript無効時の通常フォーム送信は、既存の`no-referrer`設定との組み合わせでOriginが`null`となり拒否されることを確認した。  
今回選択した`null`拒否は維持するが、JavaScript無効時の導線の扱いは本TODOの残る評価事項とする。

### ヘッダー不足の修正と残る経路

BFFの通常画面・通常404・403は、リクエストごとのnonce付きCSPとnosniffを維持する。  
Proxy対象外の静的資産404と画像処理400には、固定ヘッダー設定で読み込みを許可しないCSPを追加した。  
通常HTMLへのCSP上書きとnonceの変化はブラウザE2Eで確認した。

APIはTomcatのEngine Valveでnosniffと実行を許可しないCSPを設定する。  
通常の200、認証失敗401、不正なpercent符号化を含むパスの400でヘッダーを確認する実HTTPテストを追加し、dynamicのAPIシナリオへ接続した。  
Spring境界内に実装を閉じ、HTTPメソッド・認証契約・業務処理の依存方向は変更しない。

[Spring Securityのヘッダー機能](https://docs.spring.io/spring-security/reference/servlet/exploits/headers.html)も比較した。  
現状は`spring-security-crypto`のみを利用しており、Webセキュリティチェーンは未導入である。  
今回はアプリへのマッピング前の400にも付与するため、Tomcat共通経路での実測を根拠にValveを採用した。

前回の`next start`構成では、設定・Proxy適用前に返す308（`//search`、`/search/`等）のCSPとnosniffが欠落していた。  
これらはHTMLではなく正規化先のパスを本文とする応答だが、ヘッダーが付いたとは扱わず、既存のヘッダー不足として追跡する。  
この経路への対応は、後述のHTTP起動入口で検証する。  
リスク受容は追加しない。

#### QAレビュー

以下は`qa-test-reviewer`の固定出力契約との互換性のため英語見出しを維持する。

##### Key Findings

- ブロッキング指摘なし。
- Valveが下流処理の前にヘッダーを設定する順序と、実HTTPでの正常・拒否応答を分けて検証する。

##### Severity Assessment

- 単体テストだけではServlet前の400を保証できないため、実HTTPテストで補完する。

##### Recommended Test Improvements

- ヘッダー検査をdynamicへ接続し、既存のnonce検査と資産エラー検査を維持する。

##### Verification Plan

- API・フロント品質ゲートは成功（`work/logs/api/check.log`、`work/logs/frontend/check.log`）。
- APIの実HTTPヘッダー検査3件、BFFの基盤・ヘッダー検査4件は成功した。
- dynamicのAPI・ブラウザシナリオ、ZAP全4区分、実行時ログ検査が完了し、所有資源を片付けた。
- ZAPで10021・10038・10037の候補は出なかったが、10202が残るため終了コード`1`を維持する。
- 今回10023・90022も出なかったが、過去の情報露出候補の根拠確認が完了したとは扱わない。
- 早期リダイレクトの欠落は成功扱いにしない。

##### Flaky Risk Assessment

- 単体テストに外部依存や待機を加えず、実HTTP検査は所有確認された専用環境で実行する。

### 早期308へのヘッダー付与

Node.jsのHTTPサーバーで固定ヘッダーと読み込みを許可しないCSPを設定してから、公式のNext.jsカスタムサーバーAPIへ処理を渡す。  
Next.js内のルーティング・認証処理は維持し、通常HTMLはリクエスト単位のnonce付きCSPで上書きする。  
`//search`、`/search/`、バックスラッシュを含むパスを正規化しないHTTP要求で送り、308のステータス・Location・ヘッダーを確認する。  
バックスラッシュの正規化と末尾スラッシュ除去は段階的に行われるため、各段階の既存Locationを検証する。

以下の見出しと比較表の選択肢名は`server-architecture-reviewer`の固定出力契約との互換性のため英語表記を維持する。

#### Key Risks

- カスタムサーバーはstandalone出力と併用できないため、通常の`.next`と起動ソース・実行依存を配布単位とする。
- 起動失敗・終了漏れはランナーのhealth・PID・資源所有権確認で検知する。
- Node.jsのHTTP解析で要求として受理されない通信はNext.jsへ届かず、今回のURL正規化応答の検証対象とは区別する。

#### Recommended Decision

追加サービスや待受ポートを増やさないカスタムサーバーを採用し、既存のNext.jsルーティングへ委譲する。  
差し戻す場合は本変更の起動入口・npm script・Next.js出力設定・検査ランナーをまとめて元に戻し、以前のヘッダー不足も再発することを前提に再評価する。

| 観点 | Option A | Option B |
| --- | --- | --- |
| 選択肢 | 同一プロセスのカスタムサーバー | 前段に別プロキシを追加 |
| コスト | 追加プロセスなし | プロキシ資源と設定が必要 |
| 運用性 | 現行のhealth・PID・終了監督を利用 | 証明書・経路・所有権の管理が増える |
| 可観測性 | Next.jsと起動入口の固定イベントで分類 | 別プロキシのログ照合も必要 |
| 障害時の切り分け速度 | 同じプロセスのhealthを確認 | プロキシとBFFの両方を確認 |
| 拡張性 | ローカル学習用途の最小構成 | デプロイ時の共通境界に発展可能 |
| 結論 | 採用 | 今回は不採用 |

#### Rationale (cost, operability, observability)

- cost: 新しい依存パッケージ、サービス、ポートは増やさない。
- operability: 起動入口だけを変え、通常E2Eと検査専用環境の両方で同じ実装を使う。
- observability: 起動と未処理要求の失敗は固定のイベント名で分類し、要求本文・URL値・例外本文を記録しない。

#### Follow-up Validation Plan (tests, telemetry, checkpoints)

- tests: 早期308、nonce付き画面、403・404・資産エラー、通常の認証・予約、ランナーのポート競合と片付けを確認する。
- telemetry: 既存のNext.js・BFFログと起動入口の固定イベントを使い、外部計測基盤は追加しない。
- checkpoints: フロント品質ゲート・dynamicの全シナリオ・ZAP・実行時ログと片付けの完了を確認して対応結果を確定する。

#### 最終の検証結果

- フロント品質ゲート: 成功（`work/logs/frontend/check.log`）。
- 3ブラウザの基盤・ヘッダー検査: 15件成功（`work/logs/frontend/e2e-cross-browser.log`）。
- 最終の起動ファイル: 別の空きポートでreadyイベント、早期308、nonce付きHTML、SIGTERMによる終了コード0を確認した。
- 検査ランナーのポート競合・所有権・片付け、シナリオ判定、ZAP制御の回帰テストは成功した。
- dynamic: API・ブラウザシナリオとZAP全4区分を完走し、10021・10038・10037の候補は出なかった。
- 実行時ログの秘密情報候補はなく、所有資源の片付けが完了した。
- 早期308を含む今回の対象経路のヘッダー不足は解消したが、10202と後述の10106が残るためdynamicの終了コードは`1`とする。

性能検査の起動コマンドとready判定も新しい入口へ統一した。  
シェル構文は確認したが、[既存API・DB保護の課題](../2026-10-25-02-protect-existing-api-during-frontend-performance-check.md)が残るため性能検査自体は実行していない。  
依存パッケージは変更しておらず、必須の`npm run audit:high`は既知のHigh 4件・Moderate 11件で終了コード1だった。  
依存の残課題は[07の未完了記録](2026-10-11-07-remediate-lhci-dependencies.md)と[開発ツールのModerate対応](../2026-11-23-01-remediate-moderate-tooling-dependencies.md)を参照する。

#### 追加で検出した10106の扱い

最終ZAPで、APIログイン応答に10106のMedium候補が1件出た。  
[公式定義](https://www.zaproxy.org/docs/alerts/10106/)はHTTPのみで配信されるサイトであり、今回の合成データ専用HTTP検査環境の構成に一致する。  
ヘッダー不足や新たな情報露出と同一視せず、今回HTTPSやHSTSをローカルHTTPへ追加しない。  
外部公開・実利用のブロックは維持し、公開を検討する前にTLS構成とHTTPSへの誘導を再評価する。  
過去の40018・30001、10202の代替統制評価、JavaScript無効時の導線は引き続き本TODOの残課題である。

### 登録応答の情報露出候補の評価

10023・90022について、Origin対策前のコミット`ccf783a`の隔離コピーと現在版を比較した。  
旧版は別ポート13000で起動し、API・DB・Redisは所有確認された合成データ専用の検査環境だけを使用した。  
現在版と旧版の`package-lock.json`に差分はなく、Next.js 16.4.6と固定ZAP 2.17.0・pscanrules 77.0.0を使った。  
生の要求・応答、資格情報、Action情報は共有出力やGitに保存せず、旧版コピーとログは比較後に削除した。

以下は`security-engineer-reviewer`の固定出力契約との互換性のため英語見出しを維持する。

#### Key Findings

- SEC-ERR-01（再現した候補はLow）: 旧版への不正Origin要求は、本文が`Internal Server Error`だけの500となり、10023・90022をともに再現した。
- 10023の根拠は汎用エラー本文、90022の根拠は`HTTP/1.1 500 Internal Server Error`のステータス行だった。
- 現在版の同じ不正OriginとOrigin欠落は403となり、両候補は出なかった。
- 入力不備と重複登録は200、壊れた署名済みAction情報は400となり、旧版・現在版とも両候補は出なかった。

| 要求区分 | 旧版 | 現在版 | 現在版の10023・90022 |
| --- | --- | --- | --- |
| 有効な登録（対照） | 303 | 303 | 対照操作が成立 |
| 不正Origin | 500・両候補Low | 403 | なし |
| Origin欠落 | 200・重複登録エラー | 403 | なし |
| 入力不備 | 200 | 200 | なし |
| 重複登録 | 200 | 200 | なし |
| 壊れたAction情報 | 400 | 400 | なし |

#### Severity Assessment

固定イメージ内の`xml/debug-error-messages.txt`には`Internal Server Error`が含まれ、10023はこの汎用文字列だけでも発火する。  
90022も500ステータスだけでLowを出すため、これらの検出だけでは内部情報の漏洩を証明しない。  
再現した旧版500の本文は汎用文字列との完全一致で、内部パス・スタック・パスワードを含まなかった。  
この再現経路は情報露出の実害を示すものではなく、現在は共通Origin検証で操作前に拒否されている。

検出実装は[10023の公式ソース](https://github.com/zaproxy/zap-extensions/blob/main/addOns/pscanrules/src/main/java/org/zaproxy/zap/extension/pscanrules/InformationDisclosureDebugErrorsScanRule.java)と[90022の公式ソース](https://github.com/zaproxy/zap-extensions/blob/main/addOns/pscanrules/src/main/java/org/zaproxy/zap/extension/pscanrules/ApplicationErrorScanRule.java)を照合し、辞書と実際の判定は固定版コンテナで確認した。

#### Recommended Fixes

追加の本体修正は不要と判断し、既存のOrigin拒否と許可済みのAction状態へのエラー変換を維持する。  
検出を消すためだけの文言変更、ルール無効化、候補の一括除外は行わない。  
API・制限ストアの内部例外に対し、Action結果とログへ例外メッセージ・スタック・パスワードを含めない回帰テストを追加した。  
レンダリング境界、機能境界、秘密情報、対応ブラウザの規則を確認し、業務仕様と本体コードは変更していない。

#### Verification Plan

- フロント品質ゲート: 成功（`work/logs/frontend/check.log`）。
- 固定版ZAPによる現在版の登録応答5区分: 完了・両候補なしで終了コード0。
- 旧版比較: 不正Originの汎用500で両候補Lowを再現し、指摘ありの終了コード1を維持した。
- 評価処理の単体テスト4件: 成功。
- 単体テストは汎用500と内部詳細の区別、パスワード検出、出力への値の混入防止、分類できない500の未完了判定を確認した。
- 実行時ログ検査: 既知の合成資格情報・代表的な秘密情報形式の候補なし。
- 検査用API・BFF・DB・Redisと旧版BFFの所有資源・一時コピーは片付け済み。

現在版の再確認は、検査専用環境をランナーで起動して所有権を確認した後、次を実行する。  
検査処理は環境を起動・停止しないため、終了後は同じランナーで片付ける。

```shell
docker compose --project-directory . --project-name security-check --file compose.security.yml run --rm --no-deps -T --entrypoint python3 zap /checks/registration_error_review.py
docker compose --project-directory . --project-name security-check --file compose.security.yml run --rm --no-deps -T --entrypoint python3 zap /checks/test_registration_error_review.py
```

旧版比較には`git archive ccf783a frontend`から非公開の一時コピーを作り、同じ実行依存でビルドして13000だけに起動する。  
同じ検査コマンド末尾へ`--baseline-port-13000`を加えると、旧版の期待状態で比較する。  
この比較モードだけは固定ポート13000の旧版へ要求を送るため、通常のZAP用senderを当該一時コンテナ内で無効にする。  
通常のdynamicや現在版の検査ではsenderの制限を維持する。

#### Residual Risks

当時の生の通信記録がないため、過去の個別要求と今回の再現要求の同一性は保証しない。  
過去の全候補を一律に誤検知と断定せず、再現した検出理由と現在の登録経路での解消を根拠に、今回の情報露出候補の評価を完了する。  
追加した本文検査は代表的な内部パス・スタック・合成パスワードを対象とし、未知の情報漏洩の不存在を保証しない。  
未分類の500、非汎用エラー本文、検出理由の変化、登録経路の変更があれば再評価し、新しい候補を未確認のまま除外しない。  
40018・30001の評価は後述する。  
10202の代替統制、JavaScript無効時の導線と外部公開ブロックは維持する。

#### QAレビュー

`qa-test-reviewer`の観点で、例外情報のAction結果・ログへの非露出と検査結果の非表示性を確認した。  
ブロッキング指摘はなく、単体テストには外部通信・待機を加えず、実通信は固定版ZAPの評価へ分離した。  
分類できない500は成功扱いにせず未完了とし、本文を出力しない。

### 40018・30001の再現評価

署名済みAction情報を変形する独立した検査で、40018のHighと30001のMediumを再現した。  
今回再現した両候補は登録フォームのAction情報を対象とし、汎用500応答と接続終了を伴ったが、下記の比較からSQL実行・メモリ破損を示すものではなくAction情報の解析エラーへの検出と判断した。  
本体の追加修正やルールの無効化は行わず、通常検査の署名済みAction情報の保持と、再現用の評価手順を分けて維持する。

以下の英語見出しはセキュリティ・QAレビュースキルの固定出力契約との互換性のため維持する。

#### Key Findings

- SEC-ACT-01（自動判定High）: 固定版ZAP 2.17.0・ascanrules 84.0.0の40018と30001だけを有効にし、51要求を直列に実行して両候補を再現した。
- 候補のパラメータはいずれも署名済みAction情報で、応答本文は`Internal Server Error`との完全一致だった。
- 再送12件は登録APIに到達せず、前後の正常な対照操作2件だけがAPIへ到達した。
- 各要求後のBFFは200で応答し、検査前後のリスナーPIDは同一だった。

#### Severity Assessment

[40018の公式実装](https://github.com/zaproxy/zap-extensions/blob/main/addOns/ascanrules/src/main/java/org/zaproxy/zap/extension/ascanrules/SqlInjectionScanRule.java)は応答差やSQLエラー等から候補を判定する。  
今回の条件付き入力は真偽どちらでも同一の汎用500となり、SQL構文を含まない不正な直列化情報でも同じ本文になった。  
再送中のBFFログを前後で比較すると、登録API呼び出しは対照操作分の2件だけであり、12件の変形要求はAPI・DBへの到達前に失敗した。  
応答時間の中央値も各区分で8.69〜13.99ミリ秒で、SQL条件の真偽で一貫した遅延は見られなかった。  
時間だけを安全性の証明には使わず、API未到達と入力の扱いを主根拠とする。

[30001の公式実装](https://github.com/zaproxy/zap-extensions/blob/main/addOns/ascanrules/src/main/java/org/zaproxy/zap/extension/ascanrules/BufferOverflowScanRule.java)は2100文字の入力に対する500と`Connection: close`で候補を出す。  
今回の再現検査では元要求も接続終了を指定しており、接続終了自体はプロセス異常の証拠にならない。  
別途2100文字のAction情報を3回送ると400で拒否され、その都度後続要求は200、PIDも変わらなかった。

| 再送区分 | 回数 | 応答 | 本文・後続状態 |
| --- | --- | --- | --- |
| 通常の不正な直列化情報 | 3 | 500 | 汎用本文・後続200 |
| 条件が真となるSQL風の情報 | 3 | 500 | 同じ汎用本文・後続200 |
| 条件が偽となるSQL風の情報 | 3 | 500 | 同じ汎用本文・後続200 |
| 2100文字の情報 | 3 | 400 | 拒否・後続200 |
| 前後の正常なAction | 2 | 303・200 | 登録成立・重複の業務応答 |

今回の候補はDAOへ到達する前の解析エラーであり、DAOの保存・検索契約の検査とは分けて評価する。  
アプリの実装は変更していない。

#### Recommended Fixes

再現したパターンを、SQL Injection・Buffer Overflowの実害を示さない検出として評価を完了する。  
独立した再現用検査は候補を出したまま終了コード1を返し、通常の検査結果から候補を隠す変更は行わない。  
通常検査の設定変更だけではなく、API未到達、再送応答、PID、後続要求の正常応答を判断根拠にする。

#### Verification Plan

- API品質ゲート: 成功（`work/logs/api/check.log`）。
- 再現用能動検査: 51要求でHigh・Mediumを各1件検出し、終了コード1。
- 再送比較: 12件の変形と前後の対照2件が完了し、API呼び出しは対照分2件、リスナーPIDは不変。
- 再現用検査の単体テスト3件と共通の登録応答評価の単体テスト4件は成功。
- 実行時ログ: 既知の合成資格情報・代表的な秘密情報形式の候補なし。
- 検査専用環境はmigration・seed・API healthが成功し、終了後に所有資源を片付けた。

再確認は検査専用ランナーで準備・所有権を確認した環境だけで行う。  
各コマンドは環境を起動・停止しないため、終了時は同じランナーから片付ける。

```shell
docker compose --project-directory . --project-name security-check --file compose.security.yml run --rm --no-deps -T --entrypoint python3 zap /checks/action_metadata_review.py
docker compose --project-directory . --project-name security-check --file compose.security.yml run --rm --no-deps -T --entrypoint python3 zap /checks/action_metadata_review.py --replay-only
docker compose --project-directory . --project-name security-check --file compose.security.yml run --rm --no-deps -T --entrypoint python3 zap /checks/test_action_metadata_review.py
```

API到達を確認する際は、所有中の`work/security/<run_id>/bff.log`から`spring_api_request`かつ登録APIのrouteを持つイベント数を再送コマンドの前後で比較する。  
同時に別の検査・操作を実行せず、対照分2件だけ増えることを確認する。  
本文・資格情報・パラメータ値は出力せず、リスナーPIDも一致判定だけを記録する。

#### Residual Risks

当時の生の通信がないため、今回再現した候補と過去の個別要求との同一性を断定しない。  
過去の記録は削除せず、再現したパラメータ種別・検出ルール・応答と現在の到達境界を根拠に扱いを確定した。  
通常の入力項目で同じ候補が出る、変形要求がAPIへ到達する、非汎用のエラー、PID変更、後続応答異常があれば再評価する。  
新たなHigh・Criticalの受容や、外部公開・実利用の許可は含めない。  
残る作業は10202の代替統制・JavaScript無効時の導線の整理と、10106を含む全体の完了判断である。

#### QAレビュー

- Key Findings: ブロッキング指摘なし。
- Severity Assessment: 再現した候補は指摘として維持し、未完了・要求数ゼロを成功扱いにしない。
- Recommended Test Improvements: 検査処理の非表示性・判定の回帰テストを追加した。
- Verification Plan: 実通信による再現評価とモックによる検査制御のテストを分け、どちらも成功した。
- Flaky Risk Assessment: 経過時間を単体テストの合否に使わず、外部の再送比較では補助情報として記録する。
