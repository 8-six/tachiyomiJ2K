# Reader fidelity baseline

The HTML and image are synthetic. DejaVu Sans is covered by FONT-LICENSE.txt.
The Genesis and NovelUpdates stylesheets are from `LNReader/lnreader-plugins` revision
`b0684125d1df3d3f3f89df09a504edf674a8c5c2`, under the MIT license in PLUGIN-CSS-LICENSE.txt.
They come from `public/static/src/en/{genesis,novelupdates}/customCSS.css`.
The test does not load any site or run plugin code.

Reports record baseline differences against the native reader before it applies the full author CSS profile.
The `novelFidelityStrict=true` instrumentation argument requires every box to meet the geometry tolerance.
