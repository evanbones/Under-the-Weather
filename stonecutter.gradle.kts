plugins {
    id("dev.kikugie.stonecutter")
    id("net.neoforged.moddev") version "2.0.147" apply false
    id("me.modmuss50.mod-publish-plugin") version "2.2.0" apply false
}

stonecutter active "1.21.1-fabric"

stonecutter parameters {
    val loader = node.metadata.project.substringAfterLast('-')
    constants.match(loader, "fabric", "neoforge")

    fun rename(from: String, to: String) = listOf("\\b${Regex.escape(from)}\\b", to, "\\b${Regex.escape(to)}\\b", from)
    replacements {
        regex(eval(node.metadata.version, ">=26.1")) {
            for ((a, b) in listOf(
                "ResourceLocation" to "Identifier",
                "getMinBuildHeight" to "getMinY",
                "registryOrThrow" to "lookupOrThrow",
                "camera.getPosition" to "camera.position",
                "camera.getEntity" to "camera.entity",
                "camera.getBlockPosition" to "camera.blockPosition",
            )) {
                val (p1, r1, p2, r2) = rename(a, b)
                replace(p1, r1, p2, r2)
            }
        }
        regex(eval(node.metadata.version, ">=26.2")) {
            for ((a, b) in listOf(
                "getMainCamera" to "mainCamera",
                "getCloudRenderer" to "cloudRenderer",
                "LevelRenderer;renderLevel" to "LevelRenderer;render",
                "getNightVisionScale" to "nightVisionScale",
            )) {
                val (p1, r1, p2, r2) = rename(a, b)
                replace(p1, r1, p2, r2)
            }
        }
        regex(eval(node.metadata.version, ">=26.4")) {
            val (p1, r1, p2, r2) = rename("getFluidInCamera", "getFogType")
            replace(p1, r1, p2, r2)
        }
        regex(eval(node.metadata.version, ">=26.3")) {
            for ((a, b) in listOf(
                "blaze3d.buffers.GpuBuffer" to "renderpearl.api.buffers.GpuBuffer",
                "blaze3d.buffers.GpuBufferSlice" to "renderpearl.api.buffers.GpuBufferSlice",
                "blaze3d.textures.FilterMode" to "renderpearl.api.textures.FilterMode",
                "blaze3d.textures.GpuTextureView" to "renderpearl.api.textures.GpuTextureView",
                "blaze3d.systems.RenderPass" to "renderpearl.api.commands.RenderPass",
                "blaze3d.shaders.UniformType" to "renderpearl.api.pipeline.UniformType",
                "blaze3d.pipeline.BindGroupLayout" to "renderpearl.api.pipeline.BindGroupLayout",
                "blaze3d.pipeline.BlendFunction" to "renderpearl.api.pipeline.BlendFunction",
                "blaze3d.pipeline.ColorTargetState" to "renderpearl.api.pipeline.ColorTargetState",
                "blaze3d.PrimitiveTopology" to "renderpearl.api.pipeline.PrimitiveTopology",
                "blaze3d.GpuFormat" to "renderpearl.api.GpuFormat",
            )) {
                val (p1, r1, p2, r2) = rename(a, b)
                replace(p1, r1, p2, r2)
            }
        }
    }
}

stonecutter tasks {
    order("publishModrinth")
    order("publishCurseforge")
}

for (version in stonecutter.versions.map { it.version }.distinct()) tasks.register("publish$version") {
    group = "publishing"
    dependsOn(stonecutter.tasks.named("publishMods") { metadata.version == version })
}
