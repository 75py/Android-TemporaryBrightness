# 更新しても残るべきもの

公開中の版を使っている人が、新しい版に更新したときに、どうなるべきかをまとめた表です。新規インストールからの動きは、[acceptance/CHECKLIST.md](../acceptance/CHECKLIST.md)にあります。保存する設定や権限を増やすときは、この表と試験も同じPRで直します。

- **自動**: GitHub Actionsの「Update tests」で毎回確かめます。結果と画面は[最新の結果](https://github.com/75py/Android-TemporaryBrightness/tree/acceptance-results-update)で見られます。
- 公開中の版も新しい版も、ソースからビルドして**試験用の鍵で署名したもの**です。Google Playが配るファイルと、本物の鍵での更新は、ここでは確かめていません。

| 番号 | 操作 | こうなるべき | 確認 | 試験と画面 |
| --- | --- | --- | --- | --- |
| 1 | クイック設定にタイルを置いてから更新する | タイルは置いた場所に残り、そのまま使える | 自動 | `brightnessTileAndPermissionStay` 01 02 |
| 2 | 明るさを変えてから更新し、タイルをタップする | 最後に選んだ明るさになる。もう一度タップすると元に戻る | 自動 | `brightnessTileAndPermissionStay` |
| 3 | 「他のアプリの上に重ねて表示」を許可してから更新し、アプリを開く | 許可したまま | 自動 | `brightnessTileAndPermissionStay` 03 |
| 4 | 明るさを上書きしている間に更新する | 元の明るさに戻り、タイルはオフになる。1回のタップで、また最後に選んだ明るさになる | 自動 | `updateDuringAnOverrideLeavesNothingBehind` 01 02 03 |
| 5 | 製品版を、Google Playから更新する | 1から4と同じ | 実機 | なし |
