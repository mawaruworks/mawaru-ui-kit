# 振動

| 場面 | Android | iOS |
|---|---|---|
| 長押しが始まった | LongPress | impact |
| しきい値を越えた・端にしまった・選択が変わった | SegmentTick | selectionChanged |
| 並びの上を滑らせて選ぶ | SegmentFrequentTick | selectionChanged |
| 離せば実行される所まで来た | GestureThresholdActivate | impact |
| できた／だめだった | Confirm／Reject | notification |
| スイッチ | ToggleOn／ToggleOff | 標準に任せる |

ふつうのタップとドロワーでは振動させない。状態が変わった時に1回だけ。OSの対応の基本は、[spec/README.md](../README.md) 7。
