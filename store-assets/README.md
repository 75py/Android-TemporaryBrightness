# Screenshots for Google Play

`metadata/<language>/images/phoneScreenshots/` holds the finished pictures, 1080 x 1920. To draw them again:

```
python3 store-assets/render.py
```

- `screens/<language>/` holds captures of the real app on an Android 17 emulator (1080 x 2424), in Japanese and English.
  After a change to the screens, replace them with new captures, with the status bar in demo mode.
- `render.py` holds the headlines and says which capture goes where. It needs Python Playwright with Chromium
  (`pip install playwright && playwright install chromium`, or `CHROMIUM=<path>`) and the font Noto Sans CJK.
- `template.html` holds the look, so new pictures keep it.

- `bar.png`: the brightness bar over a picture that was drawn for this purpose.
- `photo.png`: the same picture without the brightness bar. A capture cannot show how bright the screen is, so
  `template.html` darkens it for the usual, low brightness.
- `tile.png`: the Quick Settings tile, on. Android 17 shows it without its name, so `render.py` draws a ring around it.
