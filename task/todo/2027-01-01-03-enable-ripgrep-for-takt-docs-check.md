# TAKT の文書検査で ripgrep を利用できるようにする

TAKT の文書検査が ripgrep を見つけられず終了する。  
文書の内容に対する検査結果を TAKT で確認できるようにする。

## ステータス
- Status: Proposed
- Updated: 2027-01-01 - 起票

## 背景

US-0005 の実装工程で、文書検査の絶対パス検査が `ERROR: ripgrep (rg) is required.` を出力し、終了コード2で失敗した。

## 課題

TAKT の完了確認から ripgrep を呼び出せず、Markdown の絶対パス検査が実行されない。

## 完了条件

- TAKT の完了確認で Markdown の絶対パス検査が実行され、結果を確認できる。

## 実装方法案

- TAKT の完了確認プロセスの `PATH` から ripgrep を参照できるようにする。
- リポジトリルートで `python3 scripts/check-docs.py` を実行する完了確認を再試行する。
