# ユーザーストーリー作成定義の未定義policy参照を整理する

レビュー・PO判断工程のpolicy参照を既存文書へ結び直した。  
一時設定環境でワークフロー全体のdoctor検証が成功し、未定義policy参照を解消した。

## ステータス
- Status: Done
- Updated: 2026-12-13 - 各工程の宣言的な定義への変更と同時に参照を整備
- Updated: 2026-12-13 - draft出力契約の外部ファイル化時に検出

## 背景

起票時は `.takt/workflows/user-story-creation/workflow.yaml` のpolicy定義が不足し、draft以外の工程にはpolicy指定が残っていた。  
一時設定環境でのdoctor検証でも、`repository-rules`、`api-architecture` などの参照先が見つからず失敗していた。

## 課題

工程ごとの必要なpolicyを既存の規則文書への直接参照として宣言し、参照と定義を整合させた。  
通常設定のprovider形式の競合は、別事案の `task/todo/2026-12-06-01-align-takt-runtime-provider-config.md` で追跡する。

## 完了条件

- 各工程に適用するpolicyと適用しないpolicyが明確になっている。
- 必要な参照先が解決し、不要な参照が残っていない。

## 実装方法案

- 各レビュー・PO判断工程のpolicy指定を見直す。
- 必要なpolicyは既存文書への直接参照として宣言し、不要な指定を削除する。
- provider設定の競合と区別して、定義の参照解決を検証する。
