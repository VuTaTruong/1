# VutaRide 3.3.0 — Offline Map Pack Manager

## Implemented
- Import `.mbtiles` through Android document picker.
- Validate SQLite integrity, required `tiles` columns and a non-zero tile count before install.
- Read optional MBTiles `metadata` values (`name`, `attribution`) and zoom bounds.
- List installed packages with file size, tile count and zoom range.
- Delete an installed package after an in-app confirmation.
- Recreate the map view after import/delete so osmdroid can rescan archive files.

## Runtime behavior
Archives are stored directly in `Configuration.getInstance().osmdroidBasePath`. osmdroid registers `.mbtiles` with `ArchiveFileFactory`; its `MapTileFileArchiveProvider` discovers supported archives in the configured archive directory. MBTiles may be displayed with a selected online tile source because MBTiles metadata does not provide a conventional tile-source name.

## Not included
- No bulk tile downloader or region selector.
- No guarantee every MBTiles package renders: test packages with the target app/osmdroid version, expected zoom range and TMS/XYZ conventions.
- Offline mode disables network tile requests; if the imported package does not cover the visible area/zoom, blank tiles are expected.

## Manual test checklist
1. Import a legally licensed `.mbtiles` file with known coverage.
2. Confirm it appears with tile count, zoom range and file size.
3. Enable OFFLINE and inspect the known covered area at several zoom levels.
4. Disable OFFLINE and confirm online tiles can load again.
5. Delete the package, reload the map and confirm it no longer appears offline.
6. Test a corrupt database, missing `tiles` table and empty `tiles` table; all must be rejected.
