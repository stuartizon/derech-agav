# Gemini portraits

Some people from before photography have no picture we can use, or only a poor one, such as a coin or a rough woodcut. For them we make a portrait in Google Gemini, in one painted style, and the app says under it "Artist's impression, made with Gemini". [ADR 0048](adr/0048-make-portraits-with-gemini-where-there-is-no-picture.md) says why. A good real picture always comes first.

The style is a 1930s gouache illustration in muted colors: clearly a painting, not a photo, so nobody takes it for a real likeness, and quiet enough to sit beside the old photos and paintings of the other stories. It doesn't use the app's own colors, which would blend into the screens around it.

## Making one

1. In Gemini, start a new chat and send the prompt below, with no other portrait attached. The words alone set the style, so keep the first paragraph and the framing, color and last paragraphs as they are.
2. Change only the subject, which way they're turned and the background line. Give their time and place, age, expression, clothes, and one object that fits their story, "held in the hand or resting naturally, not floating".
3. Check the result: nothing from the wrong century, no writing, and a face unlike the others.
4. Save it into `pipeline/out/` and add it, from `pipeline/`:

   ```sh
   ./go add-image 314 out/bruriya.png --author "Artist's impression" --licence "made with Gemini" \
       --caption "What the picture shows" --part 0.045 0.045 0.91 0.91
   ```

   The caption is a few words the app shows under the picture, at most 50 characters. Write it along with the prompt, as the scene may not be in the story.

   Gemini tends to paint a pale, ragged border, even when told not to. That `--part` cuts it off. Look at the edges, and cut more if some is left. If a hat nearly touches the top, take less off the top, so the whole hat stays in the picture.

## The prompt

With Aaron Ben Asher as the example:

```
Create a square 1:1 painted portrait in the style of a 1930s gouache illustration: visible flat brush strokes, soft two-tone shadows, no dark outlines, light paper texture. Clearly painted, not a photo and not a cartoon.

Subject: Aaron Ben Asher, a Jewish scribe and Hebrew grammarian in 10th-century Tiberias. A man of about 55 with a full greying beard and a calm, thoughtful expression. He wears a simple wrapped off-white cloth turban and a plain deep olive robe. He holds a plain cut reed pen with no metal nib. Only the top edge of an old parchment book with worn, uneven pages shows at the bottom of the picture.

Framing: head and shoulders only, turned slightly to the left, face in the center. The head, including any hat, turban or other head covering, fills no more than two thirds of the height, with clear empty background above the top of it. Nothing important in the corners, because the picture is also shown as a circle.

Background: muted grey-green, with faint hills and water, darker than the subject and only hinted at. The painting fills the whole square to the edges, with no ragged or pale border.

Colors: muted and natural, like an old painted print: olive green, umber brown, brick red, dusty grey-blue and off-white, with natural skin tones.

No readable writing, text, signature, border, halo, Star of David or modern objects.
```

## Keeping a likeness

When the person has a poor picture that shows their face, attach it, and add this after the first paragraph:

```
The attached picture is an old picture of this person. Use it only for the likeness: keep the face shape, hair, any beard, headwear and clothing. Do not copy its medium, colors, lines, frame, lettering or damage. If it shows a side view, turn the face to a three-quarter view.
```

Attach only pictures in the public domain. A CC BY-SA picture asks for a new version of it to carry the same credit and licence.

## The first two


Aaron Ben Asher was made with an earlier wording of this prompt, and Bruriya with his picture attached as a style reference, which we've stopped doing.
