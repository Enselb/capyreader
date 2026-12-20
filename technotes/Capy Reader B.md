# Capy Reader B

Changes this fork carries on top of jocmp/capyreader. Fork strings live in `values*/strings_capy_b.xml` so upstream string edits merge cleanly.

- **Name:** `app_name` is "Capy Reader B". Debug builds keep the `.debug` application ID, so they install beside the official app.
- **Embeds:** see "Other embeds" in `Native Reader.md`.
- **Image on the left:** `article_display_image_on_start` puts the image on the left, under the feed name and time; the title and summary flow beside the image and then below it (`TextAroundImage`). A line stays beside the image when it starts there, so the text below follows at the same line spacing. The summary keeps its 2 lines but may use more when they start beside the image. The favicon moves to the start of the feed name line. The large preview is unchanged.
- **Image size:** the Image preview menu offers None / Beside the text / Large; the size of the image beside the text comes from a slider (`article_display_image_size`, 48 to 104 dp in 8 steps, see `InlineImageSize`). Until it is used, the size follows the old small (56 dp) or medium (84 dp) choice.
- **Line spacing:** a slider between font size and image size (`article_display_line_spacing`, 60 to 120 % in steps of 10, see `LineSpacing`) scales the line height of titles and summaries together.
- **Futura-Sciences:** the site's current layout wraps the body in `.single-content`, which the extractor didn't select, so its `clean` rules never ran. The extractor now selects it and drops `.article-seemore` insets (a truncated teaser for another article) and the video teaser.
- **Unescaped images in RSS descriptions:** some feeds (cda.chronomania.net) escape `<br>` but leave `<img>` raw. The XML parser makes those tags child elements, which `wholeText()` dropped, so the item had no image. `ChannelFactory.markupOf` keeps them for the description and the preview image.
- **Settings backup:** Advanced > Settings backup writes the default `SharedPreferences` to JSON (`SettingsBackup`) and restores them, minus `account_id` and `article_filter`. Per-account options and feeds are not included.
- **Images in `media:group`:** feeds such as tomshardware.fr only list images in a `media:group`, which the RSS handler ignored. The first image of the group becomes the article image.
- **Feed icons:** OPML imports never looked up the site icon, so feeds had no icon or their channel image. `Account.refreshFavicons` runs after each refresh of a local account and looks up feeds that are due (`FaviconSchedule`): new ones right away, then every 30 days, or the next day when none was found.
