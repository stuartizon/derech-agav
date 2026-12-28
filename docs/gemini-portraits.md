# Gemini images

We paint the stories' images with Google Gemini, in one style, and where a scene needs explaining, the app says under it, in a few words, what's going on. About says they're made with Gemini. They began as portraits of people from before photography, and now cover everything a story can be about: people, places, things, events and words. [ADR 0050](adr/0050-paint-every-storys-picture-with-gemini.md) says why.

The style is a 1930s gouache illustration in muted colors: clearly a painting, not a photo, so nobody takes it for a real likeness. It doesn't use the app's own colors, which would blend into the screens around it.

## Choosing the scene

A generic prompt gives a generic image, so choose what to show before writing the prompt.

- Show the thing, place or event the name is about, simply: a factory for a factory, a saw for a saw, the congress itself for a congress. No invented side stories, jokes or cute animals. A Bible scene or a legend is fine when it's what the name is about.
- For a book or a journal, paint what its title means, not a page or a newspaper, unless the title gives no image.
- No person when the name is a thing or a plant. A bee on a flower is fine. End the subject with "an empty scene" to keep people out, since the style guide has people in it.
- Don't use a scene that belongs to another street's story.
- One large subject, close to the viewer, with few people and a quiet background. The image is also shown as a small circle, and far-away figures can't be read.
- Compare it with the images already made, so no two look alike.
- Give the year, the place, and each person's age, face, hair and clothes. Without them Gemini falls back on modern clothes and American scenery.
- Someone whose face is known gets a plain portrait made from a real one (see [Keeping a likeness](#keeping-a-likeness)), with one hint of their story behind them.
- Someone in living memory gets a true, dignified scene. If nobody knows their face, show them from behind at their work, or show something else from the story, rather than invent one.
- No coins or purses with Jewish people, unless the story is about them.

## The prompt

This is the prompt for Joshua. Change only the subject and the first sentence of the background:

```
Create a square 1:1 painted portrait in the style of a 1930s gouache illustration: opaque paint, visible flat brush strokes, soft two-tone shadows, light paper texture. Realistically drawn faces, hands and animals. Clearly painted, not a photo and not a cartoon. Every part of the picture has solid color, with no pale, faded or unfinished areas.

The attached picture is only a style guide from the same series. Match its paint, brush strokes, depth of color and realistic drawing. Do not copy anything it shows: not its people, faces, clothes, objects, scene or colors of single things.

Subject: Joshua, the leader of Israel in about 1200 BCE, a man of about 55 with a strong square jaw, a short dark beard with grey in it, short dark hair and a plain dark green wool cloak over a cream tunic. He stands on the bank of a wide river, about to lead his people across, breathes in deeply and looks straight ahead, a little afraid but determined, one fist held to his chest, clearly painted.

Framing: close to the viewer and large, seen from the chest up, with the face near the center and some background above the head, so that nothing on the head is cut off. Nothing important in the corners. The picture must still be clear when it is as small as a coin.

Background: The wide, fast, brown river Jordan in flood right behind him, with a far green bank and a long line of people with bundles who wait along the near bank. The background is quiet, simple and muted, with little in it, and painted more softly than the main subject. The paint covers the whole square right to all four edges, with no border, frame, margin or ragged edge.

Colors: matte, muted and a little dark, like an old painted print, with olive, brown, brick, grey-blue and off-white, with natural skin tones. Smiles show hardly any teeth.

No readable writing, letters, numbers, signature, halo or Star of David. Nothing from a later time than the scene.
```

For a place, a thing or a wider scene, write "painted picture" in place of "painted portrait", and use this framing:

```
Framing: one large, simple main subject in the center, filling about two thirds of the picture, with a strong, clear shape, seen from close by. Nothing important in the corners. The picture must still be clear when it is as small as a coin.
```

The attached image is [the portrait of Agripas](https://files.derechagav.com/app/images/f05f0d4e8d8e6d79f8a9a54ee9709599dd5816a0d11ae42573a047cec650945b.webp). Use the same one each time, so the style holds.

## Painting them

Use the model `gemini-nano-banana-3`, with a 1:1 image at 1K and `thinkingLevel` set to `minimal`. One by one, an image costs about 4 cents. Through the Batch API it's half that. Estimate the cost before a run, and paint a few first to check the style.

A single image can also be made by hand: paste the prompt into a new chat in the Gemini app, with the same portrait attached.

To fix something small, send the image back with "Keep this painting exactly as it is. Change only..." and the change.

Look at every image, at full size and as a small circle, beside the finished ones. Do it again if there's something from the wrong century or country, writing, a hand or tool that makes no sense, a face like another's, or a style that drifts toward watercolor or a cartoon.

## Adding one

Save it into `pipeline/out/` and add it, which crops it and uploads it to R2, from `pipeline/`:

```sh
./go add-image 133 out/joshua.png \
    --caption "Joshua finds the courage to lead his people on" --part 0.03 0.03 0.94 0.94
```

Give it a caption only if something specific is going on in the scene that needs explaining, such as `Pelted with etrogs in the Temple at Sukkot`. A plain portrait gets none, so leave out `--caption`. The app shows the caption under the image, in at most 50 characters. Write it along with the scene, as the scene may not be in the story. It must make sense on its own, to someone who hasn't seen any other street's story.

Gemini tends to paint a pale, ragged border, even when told not to. That `--part` cuts it off. Look at the edges, and cut more if some is left. If a hat nearly touches the top, take less off the top, so the whole hat stays in the image.

Then commit `images.json` and open a pull request (see [The images](../pipeline/README.md#the-images)).

## The story groups

Each story group has a picture of its own, for its band on My Tel Aviv's main page. It shows there at only 80 dp, so keep it simpler than a story's: one or two well-known people from the chest up, or one or two things. They stand straight on the band's color, so the picture has a transparent background. For two people, attach both their portraits, and dress them differently enough to tell apart.

Gemini can't paint a transparent background, so make one in two steps:

1. Ask for a picture 3 wide by 2 high, with the subject on the right and the background "one single, perfectly flat, even color", giving the group's color. No brush strokes, texture, gradient, light or shadow, and a clean, sharp outline.
2. Make every pixel of that color transparent, softening the few in between at the outline. Whatever they stand on, such as a stone or the ground, should end in a clean, natural edge, not be cut off or fade.

Crop it so the subject starts about a quarter of the way in, to line up with the other groups and stay clear of the text. Save it as WebP, 768 by 512 pixels. `add-image` can't be used, because it makes images square and fills in what's transparent. Upload the picture to R2 as `app/images/<sha256>.webp`, and give its SHA-256 as the group's `image` in `pipeline/data/lookup/story-groups.json`.

## Keeping a likeness

When there's a real image of the person's face, use the one that shows their best-known look. Attach it second, start the style guide paragraph with "The first attached picture", begin the subject with "the man in the second attached picture" (or "the woman"), describe the face in words too, and end the prompt with:

```
The second attached picture shows the face of the man. Keep his likeness closely, but paint him in the style of the first picture.
```

Attach only images in the public domain. A CC BY-SA image asks for a new version of it to carry the same credit and licence.
