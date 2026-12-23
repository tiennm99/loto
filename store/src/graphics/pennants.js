// One swag is 100x30 units, the same path and colours as the app's bunting.
const swag = `<path d="M0 2Q50 16 100 2" fill="none" stroke="#94A3B8" stroke-width="1.5"/>
<path d="M3 5h19l-9.5 18z" fill="#E11D48"/><path d="M28 9h19l-9.5 18z" fill="#FBBF24"/>
<path d="M53 9h19l-9.5 18z" fill="#0284C7"/><path d="M78 5h19l-9.5 18z" fill="#fff" stroke="#CBD5E1"/>`;
/** Hang swags across the page, centred, `height` px tall. */
function hangPennants(width, height) {
  const units = (width / height) * 30;
  const count = Math.ceil(units / 100);
  const start = (units - count * 100) / 2;
  const swags = Array.from({ length: count }, (_, i) => `<g transform="translate(${start + i * 100})">${swag}</g>`);
  document.getElementById("pennants").outerHTML =
    `<svg id="pennants" height="${height}" viewBox="0 0 ${units} 30">${swags.join("")}</svg>`;
}
