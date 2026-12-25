# Gemini pictures

We paint the stories' pictures with Google Gemini, in one style, and the app says under each, in a few words, what it shows. About says they're made with Gemini. They began as portraits of people from before photography, and now cover everything a story can be about: people, places, things, events and words. Stories with no picture come first. The others keep their real picture until a painted one replaces it. [ADR 0050](adr/0050-paint-every-storys-picture-with-gemini.md) says why.

The style is a 1930s gouache illustration in muted colors: clearly a painting, not a photo, so nobody takes it for a real likeness. It doesn't use the app's own colors, which would blend into the screens around it.

## Choosing the scene

A generic prompt gives a generic picture, so choose the scene before writing the prompt.

- Show one concrete moment, from the story if it has one, or else from the Bible, a legend or everyday life of the time. A joke is welcome, if it's plain to see.
- One large subject, close to the viewer. The picture is also shown as a small circle, and far-away figures can't be read.
- Compare it with the pictures already made, so no two look alike.
- Give the year, the place, and each person's age, face, hair and clothes. Without them Gemini falls back on modern clothes and American scenery.
- Someone in living memory gets a true, dignified scene. If nobody knows their face, show them from behind at their work, or show something else from the story, rather than invent one.
- No coins or purses with Jewish people, unless the story is about them.

## The prompt

This is the prompt for Samson, for the Judges. Change only the subject and the first sentence of the background:

```
Create a square 1:1 painted portrait in the style of a 1930s gouache illustration: opaque paint, visible flat brush strokes, soft two-tone shadows, light paper texture. Realistically drawn faces, hands and animals. Clearly painted, not a photo and not a cartoon. Every part of the picture has solid color, with no pale, faded or unfinished areas.

The attached picture is only a style guide from the same series. Match its paint, brush strokes, depth of color and realistic drawing. Do not copy anything it shows: not its people, faces, clothes, objects, scene or colors of single things.

Subject: Samson, the strongest of the judges, in about 1100 BCE. An enormous young man of about 25 with a friendly, broad face, a thin beard and very long black hair in seven thick braids. He wears a plain ochre tunic. He carries a huge wooden city gate on his shoulders as if it weighed nothing, one hand clearly painted on its edge.

Framing: close to the viewer and large, seen from the chest up, with the face near the center and some background above the head, so that nothing on the head is cut off. Nothing important in the corners. The picture must still be clear when it is as small as a coin.

Background: A tiny, furious gatekeeper who still hangs on to the gate and kicks his legs. A hill at dawn. It is painted a little more softly than the main subject. The paint covers the whole square right to all four edges, with no border, frame, margin or ragged edge.

Colors: muted and natural, like an old painted print, with natural skin tones. Smiles show hardly any teeth.

No readable writing, letters, numbers, signature, halo or Star of David. Nothing from a later time than the scene.
```

For a place, a thing or a wider scene, write "painted picture" in place of "painted portrait", and use this framing:

```
Framing: one large, simple main subject in the center, filling about two thirds of the picture, with a strong, clear shape, seen from close by. Nothing important in the corners. The picture must still be clear when it is as small as a coin.
```

The attached picture is [the portrait of Agripas](https://files.derechagav.com/app/images/f05f0d4e8d8e6d79f8a9a54ee9709599dd5816a0d11ae42573a047cec650945b.webp). Use the same one each time, so the style holds.

## Painting them

Use the model `gemini-nano-banana-3`, with a 1:1 picture at 1K and `thinkingLevel` set to `minimal`. One by one, a picture costs about 4 cents. Through the Batch API it's half that. Estimate the cost before a run, and paint a few first to check the style.

A single picture can also be made by hand: paste the prompt into a new chat in the Gemini app, with the same portrait attached.

Look at every picture, at full size and as a small circle, beside the finished ones. Do it again if there's something from the wrong century or country, writing, a hand or tool that makes no sense, a face like another's, or a style that drifts toward watercolor or a cartoon.

## Adding one

Save it into `pipeline/out/` and add it, from `pipeline/`:

```sh
./go add-image 749 out/samson.png --author "Artist's impression" --licence "made with Gemini" \
    --caption "Samson carries off the city gate of Gaza" --part 0.03 0.03 0.94 0.94
```

The caption is what the app shows under the picture, at most 50 characters. Write it along with the scene, as the scene may not be in the story.

Gemini tends to paint a pale, ragged border, even when told not to. That `--part` cuts it off. Look at the edges, and cut more if some is left. If a hat nearly touches the top, take less off the top, so the whole hat stays in the picture.

Then commit it and open a pull request, which uploads it and links a page to look at it on (see [The images](../pipeline/README.md#the-images)).

## Keeping a likeness

When a picture shows the person's face, attach it as well, and add this after the second paragraph:

```
The other attached picture is an old picture of this person. Use it only for the likeness: keep the face shape, hair, any beard, headwear and clothing. Do not copy its medium, colors, lines, frame, lettering or damage. If it shows a side view, turn the face to a three-quarter view.
```

Attach only pictures in the public domain. A CC BY-SA picture asks for a new version of it to carry the same credit and licence.
