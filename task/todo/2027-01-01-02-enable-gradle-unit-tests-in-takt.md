# TAKT の実行環境で Gradle の単体テストを実行できるようにする

TAKT の US-0005 実装工程では、Gradle が起動時に権限エラーになり、予約一覧の単体テストを実行できなかった。  
対象の単体テストを実行し、結果を確認できるようにする。

## ステータス
- Status: Proposed
- Updated: 2027-01-01 - 起票

## 背景

既定の Gradle ユーザーホームでは、Wrapper のロックファイルを開く際に権限エラーが発生した。  
ローカルのキャッシュを一時ディレクトリに複製して再試行すると、Gradle の `FileLockContentionHandler` の初期化がソケット操作の権限エラーで失敗した。

## 課題

テストが開始されないため、Docker を使わない本人予約一覧のユースケース単体テストも実行結果を確認できない。

## 完了条件

- TAKT の検査環境で Gradle が起動し、本人予約一覧の単体テストの結果を確認できる。

## 実装方法案

- Gradle が書き込めるユーザーホームと、起動に必要なソケット操作を許可する検査環境を確認する。
- `api` で `./gradlew test --tests '*ListOwnReservationsUseCaseTest' --console=plain` を再実行する。
