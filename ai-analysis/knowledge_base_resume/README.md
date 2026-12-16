# Resume knowledge base

This collection keeps resume/profile material separate from the programming
review knowledge bases. Upload a PDF through `POST /api/v1/knowledge/resume/upload`;
the API preprocesses it, stores normalized Markdown as `resume.md`, and rebuilds
this collection's independent vector/BM25 index. Embedded Base64 images are
decoded into private image assets, while the Markdown keeps `asset://<id>` links.
The parsed resume file and local image assets are ignored by Git to avoid
committing personal information.

Search this collection through `POST /api/v1/knowledge/search` with
`knowledge_base` set to `resume`.
Search hits containing an image link include `asset_ids`. The upload response
also includes `image_assets` with a `content_url` for each extracted image.
`GET /api/v1/knowledge/assets/{asset_id}` serves the image (or redirects to a
short-lived signed object-storage URL); append `/metadata` to inspect its
metadata. All asset routes use the same `X-Internal-Token` check as upload.

Local storage uses `data/knowledge_assets/` for image bytes and
`data/knowledge_assets.sqlite3` for metadata. For a private S3-compatible
bucket, set `KNOWLEDGE_ASSET_BACKEND=s3`, `KNOWLEDGE_ASSET_S3_BUCKET`, and
optionally `KNOWLEDGE_ASSET_S3_ENDPOINT_URL`, `KNOWLEDGE_ASSET_S3_REGION`, and
`KNOWLEDGE_ASSET_S3_PREFIX`. S3 mode stores image objects and small JSON
metadata objects in the bucket; it uses the SDK credential chain. Keep the
bucket private and set `INTERNAL_TOKEN` when the service is network reachable.
S3 mode requires a non-empty `INTERNAL_TOKEN` at startup.
The current resume collection still has a single shared `resume.md`; a
multi-user deployment needs tenant-scoped documents, indexes, and authorization
in the Java API before exposing these routes to users.
