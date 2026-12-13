import { access, cp, mkdir, stat } from "node:fs/promises";
import { resolve } from "node:path";

const root = process.cwd();
const output = resolve(root, "www");

await mkdir(output, { recursive: true });

const files = [
  "index.html",
  "app.js",
  "styles.css",
  "manifest.json",
  "service-worker.js",
  "google77efadcf94307aac.html",
  "sitemap.xml",
  "robots.txt",
];

for (const file of files) {
  const source = resolve(root, file);
  const destination = resolve(output, file);

  await access(source);
  await cp(source, destination, { force: true });

  const info = await stat(destination);
  if (!info.isFile() || info.size === 0) {
    throw new Error(`No se pudo publicar correctamente: ${file}`);
  }
  console.log(`Publicado: ${file} (${info.size} bytes)`);
}

await cp(resolve(root, "icons"), resolve(output, "icons"), {
  recursive: true,
  force: true,
});

console.log("Splash: archivos web y SEO preparados en www/");
