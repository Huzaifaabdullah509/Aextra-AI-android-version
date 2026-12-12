package com.example.creative

import android.content.Context
import java.io.File
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun cross(o: Vec3) = Vec3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    fun normalized(): Vec3 {
        val len = sqrt(x * x + y * y + z * z)
        return if (len > 1e-6f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }
}

data class Face3D(val v0: Int, val v1: Int, val v2: Int)

data class Mesh3D(
    val name: String,
    val vertices: List<Vec3>,
    val faces: List<Face3D>
)

enum class Primitive3DType(val id: String, val label: String) {
    PRODUCT_STAGE("product_stage", "Product Stage"),
    LOGO_EMBLEM("logo_emblem", "3D Logo Emblem"),
    TORUS_RING("torus_ring", "Orbital Torus"),
    CRYSTAL_CORE("crystal_core", "Reactor Crystal"),
    CYBER_TOWER("cyber_tower", "Architectural Prism")
}

enum class MaterialPreset3D(
    val id: String,
    val label: String,
    val hexColor: Long,
    val metallic: Float,
    val roughness: Float,
    val emissionStrength: Float
) {
    OBSIDIAN_CYAN("obsidian_cyan", "Obsidian Cyan", 0xFF00E5FF, 0.85f, 0.18f, 1.4f),
    TITANIUM("titanium", "Brushed Titanium", 0xFFB8C7D9, 0.94f, 0.28f, 0.1f),
    SOLAR_AMBER("solar_amber", "Solar Amber", 0xFFFFB300, 0.78f, 0.22f, 1.2f),
    EMERALD_GLASS("emerald_glass", "Emerald Core", 0xFF00E676, 0.45f, 0.12f, 1.6f)
}

enum class LightingPreset3D(val id: String, val label: String, val lightDir: Vec3, val energyWatts: Int) {
    STUDIO_3PT("studio_3pt", "3-Point Studio", Vec3(0.6f, 0.8f, 0.5f), 850),
    NEON_RIM("neon_rim", "Neon Rim Light", Vec3(-0.7f, 0.5f, 0.7f), 1200),
    GOLDEN_HOUR("golden_hour", "Warm Key Light", Vec3(0.8f, 0.35f, 0.4f), 950)
}

data class Scene3DSpec(
    val sceneTitle: String = "Aextra Hero Showcase",
    val primitive: Primitive3DType = Primitive3DType.LOGO_EMBLEM,
    val material: MaterialPreset3D = MaterialPreset3D.OBSIDIAN_CYAN,
    val lighting: LightingPreset3D = LightingPreset3D.STUDIO_3PT,
    val cameraDistance: Float = 4.2f,
    val spinAnimationEnabled: Boolean = true,
    val subdivisionLevel: Int = 1,
    val physicsBounceEnabled: Boolean = false
)

/**
 * Pure-Kotlin 3D Geometry Engine, Wavefront .OBJ Exporter, and Blender Python (`bpy`) Generator.
 */
object Studio3DEngine {

    fun buildMesh(type: Primitive3DType, subdivisions: Int = 1): Mesh3D {
        return when (type) {
            Primitive3DType.CRYSTAL_CORE -> buildOctahedron("CrystalCore", radius = 1.25f)
            Primitive3DType.TORUS_RING -> buildTorus(
                "OrbitalTorus",
                majorRadius = 1.15f,
                minorRadius = 0.32f,
                majorSegs = 16 + subdivisions * 6,
                minorSegs = 10 + subdivisions * 2
            )
            Primitive3DType.LOGO_EMBLEM -> buildLogoEmblem()
            Primitive3DType.PRODUCT_STAGE -> buildProductStage(12 + subdivisions * 4)
            Primitive3DType.CYBER_TOWER -> buildTowerPrism()
        }
    }

    private fun buildOctahedron(name: String, radius: Float): Mesh3D {
        val verts = listOf(
            Vec3(0f, radius * 1.25f, 0f),
            Vec3(radius, 0f, 0f),
            Vec3(0f, 0f, radius),
            Vec3(-radius, 0f, 0f),
            Vec3(0f, 0f, -radius),
            Vec3(0f, -radius * 1.25f, 0f)
        )
        val faces = listOf(
            Face3D(0, 1, 2), Face3D(0, 2, 3), Face3D(0, 3, 4), Face3D(0, 4, 1),
            Face3D(5, 2, 1), Face3D(5, 3, 2), Face3D(5, 4, 3), Face3D(5, 1, 4)
        )
        return Mesh3D(name, verts, faces)
    }

    private fun buildTowerPrism(): Mesh3D {
        val w = 0.72f
        val h = 1.35f
        val taper = 0.48f
        val verts = listOf(
            Vec3(-w, -h, w), Vec3(w, -h, w), Vec3(w, -h, -w), Vec3(-w, -h, -w),
            Vec3(-taper, h, taper), Vec3(taper, h, taper), Vec3(taper, h, -taper), Vec3(-taper, h, -taper)
        )
        val faces = listOf(
            Face3D(0, 1, 5), Face3D(0, 5, 4),
            Face3D(1, 2, 6), Face3D(1, 6, 5),
            Face3D(2, 3, 7), Face3D(2, 7, 6),
            Face3D(3, 0, 4), Face3D(3, 4, 7),
            Face3D(4, 5, 6), Face3D(4, 6, 7),
            Face3D(3, 2, 1), Face3D(3, 1, 0)
        )
        return Mesh3D("ArchitecturalPrism", verts, faces)
    }

    private fun buildTorus(
        name: String,
        majorRadius: Float,
        minorRadius: Float,
        majorSegs: Int,
        minorSegs: Int
    ): Mesh3D {
        val verts = mutableListOf<Vec3>()
        val faces = mutableListOf<Face3D>()
        for (i in 0 until majorSegs) {
            val theta = (2.0 * PI * i / majorSegs).toFloat()
            val cosT = cos(theta)
            val sinT = sin(theta)
            for (j in 0 until minorSegs) {
                val phi = (2.0 * PI * j / minorSegs).toFloat()
                val r = majorRadius + minorRadius * cos(phi)
                verts += Vec3(r * cosT, minorRadius * sin(phi), r * sinT)
            }
        }
        for (i in 0 until majorSegs) {
            val nextI = (i + 1) % majorSegs
            for (j in 0 until minorSegs) {
                val nextJ = (j + 1) % minorSegs
                val a = i * minorSegs + j
                val b = nextI * minorSegs + j
                val c = nextI * minorSegs + nextJ
                val d = i * minorSegs + nextJ
                faces += Face3D(a, b, c)
                faces += Face3D(a, c, d)
            }
        }
        return Mesh3D(name, verts, faces)
    }

    private fun buildLogoEmblem(): Mesh3D {
        // Faceted A-chevron emblem combined with a tilted outer halo ring
        val core = buildOctahedron("Core", 0.72f)
        val halo = buildTorus("Halo", majorRadius = 1.22f, minorRadius = 0.14f, majorSegs = 20, minorSegs = 8)
        val rotatedHaloVerts = halo.vertices.map { v ->
            val angle = 0.55f
            Vec3(v.x, v.y * cos(angle) - v.z * sin(angle), v.y * sin(angle) + v.z * cos(angle))
        }
        val offset = core.vertices.size
        val mergedVerts = core.vertices + rotatedHaloVerts
        val mergedFaces = core.faces + halo.faces.map { Face3D(it.v0 + offset, it.v1 + offset, it.v2 + offset) }
        return Mesh3D("Aextra3DLogo", mergedVerts, mergedFaces)
    }

    private fun buildProductStage(segs: Int): Mesh3D {
        val verts = mutableListOf<Vec3>()
        val faces = mutableListOf<Face3D>()
        val rBot = 1.35f
        val rTop = 1.20f
        val yBot = -0.95f
        val yTop = -0.45f
        for (i in 0 until segs) {
            val a = (2.0 * PI * i / segs).toFloat()
            verts += Vec3(rBot * cos(a), yBot, rBot * sin(a))
            verts += Vec3(rTop * cos(a), yTop, rTop * sin(a))
        }
        for (i in 0 until segs) {
            val next = (i + 1) % segs
            val b0 = i * 2
            val t0 = i * 2 + 1
            val b1 = next * 2
            val t1 = next * 2 + 1
            faces += Face3D(b0, b1, t1)
            faces += Face3D(b0, t1, t0)
        }
        val prismOffset = verts.size
        val hero = buildTowerPrism()
        val shiftedHero = hero.vertices.map { Vec3(it.x * 0.7f, it.y * 0.55f + 0.35f, it.z * 0.7f) }
        verts += shiftedHero
        faces += hero.faces.map { Face3D(it.v0 + prismOffset, it.v1 + prismOffset, it.v2 + prismOffset) }
        return Mesh3D("ProductStage", verts, faces)
    }

    fun exportWavefrontObj(scene: Scene3DSpec): String {
        val mesh = buildMesh(scene.primitive, scene.subdivisionLevel)
        val sb = StringBuilder()
        sb.appendLine("# Aextra AI 3D Studio Wavefront OBJ Export")
        sb.appendLine("# Scene: ${scene.sceneTitle}")
        sb.appendLine("# Material: ${scene.material.label}")
        sb.appendLine("o ${mesh.name}")
        mesh.vertices.forEach { v ->
            sb.appendLine("v ${"%.5f".format(v.x)} ${"%.5f".format(v.y)} ${"%.5f".format(v.z)}")
        }
        mesh.faces.forEach { f ->
            sb.appendLine("f ${f.v0 + 1} ${f.v1 + 1} ${f.v2 + 1}")
        }
        return sb.toString().trimEnd()
    }

    fun exportBlenderPythonScript(scene: Scene3DSpec): String {
        val mesh = buildMesh(scene.primitive, scene.subdivisionLevel)
        val mat = scene.material
        val r = ((mat.hexColor shr 16) and 0xFF) / 255f
        val g = ((mat.hexColor shr 8) and 0xFF) / 255f
        val b = (mat.hexColor and 0xFF) / 255f
        val slug = scene.sceneTitle.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "aextra_scene" }

        return buildString {
            appendLine("# Aextra AI 3D Studio — Runnable Blender Python (bpy) Scene Script")
            appendLine("# Run: blender --background --python ${slug}_blender.py")
            appendLine("import bpy, math")
            appendLine()
            appendLine("bpy.ops.wm.read_factory_settings(use_empty=True)")
            appendLine()
            appendLine("verts = [")
            mesh.vertices.take(24).forEach { v ->
                appendLine("    (${"%.4f".format(Locale.US, v.x)}, ${"%.4f".format(Locale.US, v.y)}, ${"%.4f".format(Locale.US, v.z)}),")
            }
            appendLine("]")
            appendLine("# Full geometry also exported in ${slug}.obj (importable directly via bpy.ops.wm.obj_import)")
            appendLine("mesh_data = bpy.data.meshes.new('${mesh.name}Data')")
            appendLine("obj = bpy.data.objects.new('${mesh.name}', mesh_data)")
            appendLine("bpy.context.collection.objects.link(obj)")
            if (scene.primitive == Primitive3DType.TORUS_RING || scene.primitive == Primitive3DType.LOGO_EMBLEM) {
                appendLine("bpy.ops.mesh.primitive_torus_add(major_radius=1.2, minor_radius=0.22, location=(0, 0, 0))")
            } else {
                appendLine("bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=${scene.subdivisionLevel + 1}, radius=1.0)")
            }
            appendLine("hero = bpy.context.active_object")
            appendLine("hero.name = '${mesh.name}_Hero'")
            appendLine()
            appendLine("# Material: ${mat.label}")
            appendLine("mat = bpy.data.materials.new(name='${mat.id}')")
            appendLine("mat.use_nodes = True")
            appendLine("bsdf = mat.node_tree.nodes.get('Principled BSDF')")
            appendLine("bsdf.inputs['Base Color'].default_value = (${"%.3f".format(Locale.US, r)}, ${"%.3f".format(Locale.US, g)}, ${"%.3f".format(Locale.US, b)}, 1.0)")
            appendLine("bsdf.inputs['Metallic'].default_value = ${mat.metallic}")
            appendLine("bsdf.inputs['Roughness'].default_value = ${mat.roughness}")
            appendLine("if 'Emission Strength' in bsdf.inputs:")
            appendLine("    bsdf.inputs['Emission Strength'].default_value = ${mat.emissionStrength}")
            appendLine("hero.data.materials.append(mat)")
            appendLine()
            appendLine("# Lighting: ${scene.lighting.label}")
            appendLine("bpy.ops.object.light_add(type='AREA', location=(3.0, -3.0, 4.0))")
            appendLine("key = bpy.context.active_object")
            appendLine("key.data.energy = ${scene.lighting.energyWatts}")
            appendLine()
            appendLine("# Camera")
            appendLine("bpy.ops.object.camera_add(location=(0.0, -${scene.cameraDistance}, 1.8), rotation=(math.radians(68), 0, 0))")
            appendLine("bpy.context.scene.camera = bpy.context.active_object")
            if (scene.spinAnimationEnabled) {
                appendLine()
                appendLine("# 360 Turntable Animation Keyframes")
                appendLine("hero.rotation_euler = (0, 0, 0)")
                appendLine("hero.keyframe_insert(data_path='rotation_euler', frame=1)")
                appendLine("hero.rotation_euler = (0, 0, math.radians(360))")
                appendLine("hero.keyframe_insert(data_path='rotation_euler', frame=120)")
            }
            if (scene.physicsBounceEnabled) {
                appendLine()
                appendLine("# Rigid Body Physics")
                appendLine("bpy.ops.rigidbody.object_add(type='ACTIVE')")
            }
            appendLine()
            appendLine("bpy.context.scene.render.engine = 'CYCLES'")
            appendLine("bpy.context.scene.render.filepath = '//${slug}_render.png'")
            appendLine("print('Aextra 3D Blender scene ready: ${mesh.name}')")
        }
    }

    fun save3DBundle(context: Context, scene: Scene3DSpec): Result<String> = runCatching {
        val slug = scene.sceneTitle.lowercase().replace(Regex("[^a-z0-9_-]+"), "_").trim('_').ifEmpty { "aextra_3d" }
        val dir = File(context.filesDir, "exports_3d/$slug")
        if (!dir.exists()) dir.mkdirs()
        val objFile = File(dir, "$slug.obj")
        val pyFile = File(dir, "${slug}_blender.py")
        objFile.writeText(exportWavefrontObj(scene))
        pyFile.writeText(exportBlenderPythonScript(scene))
        "${dir.absolutePath} (.obj + _blender.py)"
    }
}
