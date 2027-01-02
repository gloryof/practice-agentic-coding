# TAKT の API 検査で Docker に接続できるようにする

TAKT の API 検査で Testcontainers が Docker に接続できず、PostgreSQL を使うテストが初期化に失敗する。  
TAKT の検査環境で統合テストを実行できる状態にする。

## ステータス

- Status: Done
- Updated: 2027-01-01 - 起票
- Updated: 2027-01-02 - TAKT の API 検査で PostgreSQL を使う DAO 統合テストの成功を確認

## 背景

US-0005 の実装を検査した際、Testcontainers が標準の Docker ソケットを見つけられなかった。  
Rancher Desktop のソケットは存在したが、作業環境からの接続は権限エラーになった。

## 課題

既存の DAO 統合テストが PostgreSQL を初期化できず、API 全体の検証が中断する。

## 完了条件

- TAKT の API 検査から Docker に接続できる。
- PostgreSQL を使う DAO 統合テストが初期化を完了し、テストの結果を確認できる。

## 実装方法案

- [API の環境設定](../../../api/README.md)に沿って、検査プロセスから標準の Docker ソケットを参照できるようにする。
- TAKT の実行環境に Docker ソケットへの接続権限を設定し、API 検査を再実行する。

## 検証結果

TAKT の `api-check-smoke` が `api-check` を自動起動し、終了コード `0` を記録した。  
今回の Gradle 実行で `:test` が実行され、PostgreSQL を使う `ReservationDaoTest` の5件がすべて成功した。
