# 更新の試験の結果(1.0.7から)

✅ 合格: 2件の試験のうち2件が成功しました。👤の1項目は自動では試せません。

公開中の1.0.7を入れて設定し、そこへ新しい版を上書きで入れて、残るべきものが残るかを試しました。どちらもソースからビルドし、**試験用の鍵で署名したもの**です。Google Playが配るファイルそのものではありません。

`main`, [run](https://github.com/75py/Android-TemporaryBrightness/actions/runs/53307194008)

## 「こう動くべき」の一覧
| 番号 | 操作 | こうなるべき | 結果 | 画面 |
| --- | --- | --- | --- | --- |
| 1 | クイック設定にタイルを置いてから更新する | タイルは置いた場所に残り、そのまま使える | ✅ | <a href="brightnessTileAndPermissionStay-01-before.png"><img src="brightnessTileAndPermissionStay-01-before.png" width="130"></a> <a href="brightnessTileAndPermissionStay-02-after.png"><img src="brightnessTileAndPermissionStay-02-after.png" width="130"></a> |
| 2 | 明るさを変えてから更新し、タイルをタップする | 最後に選んだ明るさになる。もう一度タップすると元に戻る | ✅ |  |
| 3 | 「他のアプリの上に重ねて表示」を許可してから更新し、アプリを開く | 許可したまま | ✅ | <a href="brightnessTileAndPermissionStay-03-app.png"><img src="brightnessTileAndPermissionStay-03-app.png" width="130"></a> |
| 4 | 明るさを上書きしている間に更新する | 元の明るさに戻り、タイルはオフになる。1回のタップで、また最後に選んだ明るさになる | ✅ | <a href="updateDuringAnOverrideLeavesNothingBehind-01-before.png"><img src="updateDuringAnOverrideLeavesNothingBehind-01-before.png" width="130"></a> <a href="updateDuringAnOverrideLeavesNothingBehind-02-after.png"><img src="updateDuringAnOverrideLeavesNothingBehind-02-after.png" width="130"></a> <a href="updateDuringAnOverrideLeavesNothingBehind-03-on-again.png"><img src="updateDuringAnOverrideLeavesNothingBehind-03-on-again.png" width="130"></a> |
| 5 | 製品版を、Google Playから更新する | 1から4と同じ | 👤 人が確認 |  |

## 試験ごとの画面

### ✅ brightnessTileAndPermissionStay

<img src="brightnessTileAndPermissionStay-01-before.png" width="260" title="brightnessTileAndPermissionStay-01-before">
<img src="brightnessTileAndPermissionStay-02-after.png" width="260" title="brightnessTileAndPermissionStay-02-after">
<img src="brightnessTileAndPermissionStay-03-app.png" width="260" title="brightnessTileAndPermissionStay-03-app">

### ✅ updateDuringAnOverrideLeavesNothingBehind

<img src="updateDuringAnOverrideLeavesNothingBehind-01-before.png" width="260" title="updateDuringAnOverrideLeavesNothingBehind-01-before">
<img src="updateDuringAnOverrideLeavesNothingBehind-02-after.png" width="260" title="updateDuringAnOverrideLeavesNothingBehind-02-after">
<img src="updateDuringAnOverrideLeavesNothingBehind-03-on-again.png" width="260" title="updateDuringAnOverrideLeavesNothingBehind-03-on-again">
