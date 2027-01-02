# Temporary Brightnessの動作一覧

このアプリがどう動くべきかをまとめた表です。画面や機能を変えるときは、この表と試験も同じPRで直します。

- **自動**: GitHub Actionsの受け入れ試験で毎回確かめます。結果と画面は[最新の結果](https://github.com/75py/Android-TemporaryBrightness/tree/acceptance-results)で見られます。
- **実機**: エミュレーターでは確かめられないため、人が実機で確かめます。

「試験と画面」の数字は、その試験で撮った画面の番号です。

## 最初の準備

| 番号 | 操作 | こうなるべき | 確認 | 試験と画面 |
| --- | --- | --- | --- | --- |
| 1 | 初めてアプリを開く | 「他のアプリの上に重ねて表示」の許可が必要なことが説明される | 自動 | `firstLaunchLeadsToTheOverlayPermission` 01 |
| 2 | 「Grant permission」をタップし、設定で許可する | 許可の設定画面が開き、アプリに戻ると許可済みと表示される | 自動 | `firstLaunchLeadsToTheOverlayPermission` 02 03 |
| 3 | 許可を与える前に、クイック設定のタイルをタップする | 何も変わらない | 自動 | `tileDoesNothingWithoutThePermission` 01 |

## 明るさの変更

| 番号 | 操作 | こうなるべき | 確認 | 試験と画面 |
| --- | --- | --- | --- | --- |
| 4 | クイック設定のタイルをタップする | 画面が一時的な明るさになり、調整用のバーが表示される | 自動 | `tileOverridesTheBrightnessUntilItIsTappedAgain` 01 02 |
| 5 | バーを動かす | 画面の明るさが変わる | 自動 | `tileOverridesTheBrightnessUntilItIsTappedAgain` 03 |
| 6 | バーから指を離して待つ | バーが消え、明るさはそのまま保たれる | 自動 | `tileOverridesTheBrightnessUntilItIsTappedAgain` 03 |
| 21 | タイルをタップし、バーに触らずに待つ | バーが5秒ほど表示されてから消える。明るさはそのまま保たれる | 自動 | `barWaitsForATouchAndThenHides` 01 |
| 7 | 明るさを変えたまま、ほかのアプリを使う | 明るさが保たれ、ほかのアプリをふつうに操作できる | 自動 | `otherAppsCanBeUsedWhileTheBrightnessIsOverridden` 01 |
| 8 | もう一度タイルをタップする | 元の明るさに戻る | 自動 | `tileOverridesTheBrightnessUntilItIsTappedAgain` 04 |
| 9 | 元に戻してから、またタイルをタップする | 前回選んだ明るさになる | 自動 | `tileOverridesTheBrightnessUntilItIsTappedAgain` |
| 10 | 画面を消して、またつける | 元の明るさに戻る | 自動 | `turningTheScreenOffEndsTheOverride` 01 |

## 使い方の説明とメニュー

| 番号 | 操作 | こうなるべき | 確認 | 試験と画面 |
| --- | --- | --- | --- | --- |
| 11 | アプリの説明を最後まで読む | 設定方法と使い方が最後まで表示される | 自動 | `instructionsCanBeReadToTheEnd` 01 02 |
| 12 | 「Privacy policy」をタップする | プライバシーポリシーのページが開く | 自動 | `linksAndLicensesOpen` 02 |
| 13 | 「Source code」をタップする | GitHubのページが開く | 自動 | `linksAndLicensesOpen` 03 |
| 14 | 「Open source license」をタップする | ライセンスの一覧が開く | 自動 | `linksAndLicensesOpen` 01 |

## 端末の状態が変わったとき

| 番号 | 操作 | こうなるべき | 確認 | 試験と画面 |
| --- | --- | --- | --- | --- |
| 15 | 明るさを変えたまま、画面の向きを変える | 明るさが保たれる | 自動 | `otherAppsCanBeUsedWhileTheBrightnessIsOverridden` 02 |
| 16 | 明るさを変えたまま、端末の言語を日本語に変える | 明るさが保たれ、タイルの表示が日本語になる | 自動 | `overrideStaysWhenTheDeviceChanges` 01 |
| 17 | 明るさを変えたまま、折りたたみ端末を開く | 内側の画面でも明るさが保たれ、タイルで元に戻せる | 自動 | `overrideStaysWhenTheDeviceChanges` 02 |
| 18 | 折りたたみ端末を開いた状態で、アプリを開く | 内側の画面でも崩れずに表示される。右上のメニューは「⋮」だけで、文字は付かない | 自動 | `overrideStaysWhenTheDeviceChanges` 03 |
| 19 | 日本語の設定でアプリを開く | メニューも含めて日本語で表示される | 自動 | `japaneseIsShown` 01 02 03 04 |
| 20 | 閉じた端末を横向きにして、アプリを使う | 説明を最後まで読める。右上のメニューは「⋮」だけで、文字は付かない | 自動 | `appCanBeReadInLandscape` 01 02 |
