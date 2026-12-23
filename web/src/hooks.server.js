/**
 * `src/app.html` is written for the game: its title and description come
 * first in the head, and its splash waits for scripts to remove it. A page
 * rendered into the HTML brings its own title and description and must be
 * readable without scripts, so the game's are taken out. Runs at build time
 * only, while prerendering.
 * @type {import("@sveltejs/kit/hooks").Handle}
 */
export async function handle({ event, resolve }) {
  if (event.route.id !== "/privacy") return resolve(event);
  return resolve(event, {
    transformPageChunk: ({ html }) =>
      html
        .replace(/<title>[^<]*<\/title>/, "")
        .replace(/<meta\s+name="description"[^>]*>/, "")
        .replace(/<p id="splash"[^>]*>[^<]*<\/p>/, ""),
  });
}
