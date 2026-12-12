# Capy Reader B

Changes this fork carries on top of jocmp/capyreader. Fork strings live in `values*/strings_capy_b.xml` so upstream string edits merge cleanly.

- **Name:** `app_name` is "Capy Reader B". Debug builds keep the `.debug` application ID, so they install beside the official app.
- **Embeds:** see "Other embeds" in `Native Reader.md`.
- **Image on the left:** `article_display_image_on_start` puts the small and medium previews on the left, under the feed name and time; the title and summary flow beside the image and then below it (`TextAroundImage`, which measures the lines that fit beside the image and continues the text underneath). The favicon moves to the start of the feed name line. The large preview is unchanged.
- **Futura-Sciences:** the site's current layout wraps the body in `.single-content`, which the extractor didn't select, so its `clean` rules never ran. The extractor now selects it and drops `.article-seemore` insets (a truncated teaser for another article) and the video teaser.
- **Unescaped images in RSS descriptions:** some feeds (cda.chronomania.net) escape `<br>` but leave `<img>` raw. The XML parser makes those tags child elements, which `wholeText()` dropped, so the item had no image. `ChannelFactory.markupOf` keeps them for the description and the preview image.
- **Settings backup:** Advanced > Settings backup writes the default `SharedPreferences` to JSON (`SettingsBackup`) and restores them, minus `account_id` and `article_filter`. Per-account options and feeds are not included.
