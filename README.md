# Under the Weather

<a href='https://fabricmc.net'><img alt="fabric" height="56" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/supported/fabric_vector.svg"></a>
<a href='https://neoforged.net/'><img alt="neoforge" height="56" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/supported/neoforge_vector.svg"></a> <a href='https://www.youtube.com/watch?v=EvAhPPejzBQ'><img alt="bailey" height="56" src="https://raw.githubusercontent.com/Kayladillo/myimagehub/12ee0de5f2f6dc74d6f3327516517b90c9ffd7b5/cozy.svg"></a>

Under the Weather adds new atmospheric weather types, ground fog, morning mist, and tree leaves now frost over in the snow!

## Clouds

* Skies can be clear, mostly clear, partly cloudy, and cloudy, and cloud over before it rains.
* Cloudy skies dim the sunlight and hide the sun, even without rain.
* Clouds fade smoothly from one state to the next.

## Fog

* Fog sometimes rolls in on dry days and settles in low ground.
* Mist hangs over valleys on some mornings, and always after a rainy night.
* The fog appearance changes with the biome.

## Frosted leaves

Leaves slowly turn white while snow falls on them, and green again once it stops. The
`under_the_weather:whitens_in_snowfall` block tag determines which leaves can frost over.

## Commands

`/weather` also accepts `mostly_clear`, `partly_cloudy`, `cloudy`, and `fog`, each with an optional duration.

Everything can be changed in `config/under_the_weather.json`, or in game with [YACL](https://modrinth.com/mod/yacl)
installed.

## Compatibility

* [Better Cloud Shadows](https://modrinth.com/mod/better-cloud-shadows): shadows follow the changing clouds.
* [Cirrus](https://modrinth.com/mod/cirrus): its clouds follow the cloud cover.
* [Voxy](https://modrinth.com/mod/voxy): fog reaches distant terrain.
* Shader packs draw their own fog, so simple fog is used while one is active.

More mod compatibility may be considered for the future.

## License

![Code license (MIT)](https://img.shields.io/badge/code%20license-MIT-green.svg?style=flat-square)
![Asset license (ARR)](https://img.shields.io/badge/asset%20license-ARR-red.svg?style=flat-square)

This project uses a dual-license model:

Code: All source code found in this repository is licensed under the MIT License.

Resources: All assets, including textures and models, are All Rights Reserved.
