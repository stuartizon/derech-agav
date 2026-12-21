# Gemini portraits

Some people from long ago have no picture we can use. For them we make a portrait in Google Gemini, in one painted style, and the app says under it "Artist's impression, made with Gemini". [ADR 0048](adr/0048-make-portraits-with-gemini-where-there-is-no-picture.md) says why. A real picture always comes first.

The style is a 1930s gouache illustration in muted colors: clearly a painting, not a photo, so nobody takes it for a real likeness, and quiet enough to sit beside the old photos and paintings of the other stories. It doesn't use the app's own colors, which would blend into the screens around it.

## Making one

1. In Gemini, attach the reference picture, [Aaron Ben Asher](../pipeline/data/images/250.webp), and send the prompt below. The picture matters as much as the words: it's what keeps the portraits looking like a set.
2. Change only the subject, which way they're turned and the background. Give their time and place, age, expression, clothes, and one object that fits their story.
3. Check the result: nothing from the wrong century, no writing, and a face unlike the others.
4. Save it into `pipeline/out/` and add it, from `pipeline/`:

   ```sh
   ./go add-image 314 out/bruriya.png --author "Artist's impression" --licence "made with Gemini" \
       --source https://github.com/stuartizon/derech-agav/blob/main/docs/gemini-portraits.md \
       --part 0.045 0.045 0.91 0.91
   ```

   Gemini tends to paint a pale, ragged border, even when told not to. That `--part` cuts it off. Look at the edges, and cut more if some is left.

## The prompt

This made Bruriya, with the picture of Aaron Ben Asher attached:

```
Use the attached picture only as a style reference: same gouache brushwork, muted palette, paper texture, lighting and framing. Paint a different person with a clearly different face.

Subject: Bruriya, a learned Jewish woman in the Galilee in the 2nd century. About 35, dark eyes, an intelligent, confident expression. She wears a dusty brick-red wool robe and an off-white head covering over dark hair. The top edge of a partly open parchment scroll shows at the bottom of the picture.

Framing: square 1:1, head and shoulders only, turned slightly to the right, a little space above the head. The painting fills the whole square to the edges, with no ragged or pale border.

Background: muted grey-blue, with a faint hint of a stone wall and an olive tree.

No readable writing, text, signature, halo or modern objects.
```

## The prompt with no reference picture

This made Aaron Ben Asher, the reference picture, with nothing attached. It describes the style in full, so use it to start the style again if the reference stops working, such as in a new version of Gemini:

```
Create a square 1:1 painted portrait in the style of a 1930s gouache illustration: visible flat brush strokes, soft two-tone shadows, no dark outlines, light paper texture. Clearly painted, not a photo and not a cartoon.

Subject: Aaron Ben Asher, a Jewish scribe and Hebrew grammarian in 10th-century Tiberias. A man of about 55 with a full greying beard and a calm, thoughtful expression. He wears a simple wrapped off-white cloth turban and a plain deep olive robe. He holds a plain cut reed pen with no metal nib. Only the top edge of an old parchment book with worn, uneven pages shows at the bottom of the picture.

Framing: head and shoulders only, turned slightly to the left, face in the center. The face and turban fill about two thirds of the height, with a little space above the turban. Nothing important in the corners, because the picture is also shown as a circle.

Background: muted grey-green, darker than the turban, with only a faint hint of hills and water. The painting fills the whole square.

Colors: muted and natural, like an old painted print: olive green, umber brown, brick red, dusty grey-blue and off-white, with natural skin tones. No bright blue, no yellow sand, no pink.

No readable writing, text, signature, border, halo or modern objects.
```
