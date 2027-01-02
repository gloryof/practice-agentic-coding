# TAKT の文書検査で ripgrep を利用できるようにする

TAKT の文書検査が ripgrep を見つけられず終了する。  
文書の内容に対する検査結果を TAKT で確認できるようにする。

## ステータス
- Status: Done
- Updated: 2027-01-01 - 起票
- Updated: 2027-01-02 - ripgrep がない環境で TAKT の文書検査が成功することを確認

## 背景

US-0005 の実装工程で、文書検査の絶対パス検査が `ERROR: ripgrep (rg) is required.` を出力し、終了コード2で失敗した。

## 課題

TAKT の完了確認から ripgrep を呼び出せず、Markdown の絶対パス検査が実行されない。

## 完了条件

- TAKT の完了確認で Markdown の絶対パス検査が実行され、結果を確認できる。

## 実装方法案

- TAKT の完了確認プロセスの `PATH` から ripgrep を参照できるようにする。
- リポジトリルートで `python3 scripts/check-docs.py` を実行する完了確認を再試行する。

## 検証結果

現行の文書検査は `rg` が見つからない場合、`grep` で絶対パスを検査する。  
`rg` を検出できない `PATH` で TAKT 0.83.0 を起動し、検証用ワークフローのコマンドステップから `python3 scripts/check-docs.py api/README.md` を実行した。  
絶対パス検査の成功メッセージと終了コード `0` を確認した。
