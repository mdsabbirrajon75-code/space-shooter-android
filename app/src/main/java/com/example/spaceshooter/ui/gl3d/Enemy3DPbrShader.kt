package com.example.spaceshooter.ui.gl3d

import android.opengl.GLES20

/**
 * Single-pass mobile-optimized PBR metallic-roughness + thruster exhaust GLSL shader pair
 * targeting OpenGL ES 2.0 for crisp 60fps 3D spacecraft rendering without shadow-map overhead.
 */
class Enemy3DPbrShader {

    val programId: Int
    val thrusterProgramId: Int

    // Main PBR mesh uniforms & attributes
    val aPosition: Int
    val aNormal: Int
    val aTexCoord: Int

    val uMvpMatrix: Int
    val uModelMatrix: Int
    val uCameraPos: Int
    val uBaseColor: Int
    val uMetallic: Int
    val uRoughness: Int
    val uEmissive: Int
    val uRimColor: Int
    val uUseTexture: Int
    val uBaseTexture: Int
    val uPulsePhase: Int
    val uHitFlash: Int

    // Volumetric thruster exhaust plume uniforms & attributes
    val tPosition: Int
    val tMvpMatrix: Int
    val tInnerColor: Int
    val tOuterColor: Int
    val tIntensity: Int

    init {
        programId = linkProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        aTexCoord = GLES20.glGetAttribLocation(programId, "aTexCoord")

        uMvpMatrix = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uModelMatrix = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uCameraPos = GLES20.glGetUniformLocation(programId, "uCameraPos")
        uBaseColor = GLES20.glGetUniformLocation(programId, "uBaseColor")
        uMetallic = GLES20.glGetUniformLocation(programId, "uMetallic")
        uRoughness = GLES20.glGetUniformLocation(programId, "uRoughness")
        uEmissive = GLES20.glGetUniformLocation(programId, "uEmissive")
        uRimColor = GLES20.glGetUniformLocation(programId, "uRimColor")
        uUseTexture = GLES20.glGetUniformLocation(programId, "uUseTexture")
        uBaseTexture = GLES20.glGetUniformLocation(programId, "uBaseTexture")
        uPulsePhase = GLES20.glGetUniformLocation(programId, "uPulsePhase")
        uHitFlash = GLES20.glGetUniformLocation(programId, "uHitFlash")

        thrusterProgramId = linkProgram(THRUSTER_VERTEX_SHADER, THRUSTER_FRAGMENT_SHADER)
        tPosition = GLES20.glGetAttribLocation(thrusterProgramId, "aPosition")
        tMvpMatrix = GLES20.glGetUniformLocation(thrusterProgramId, "uMvpMatrix")
        tInnerColor = GLES20.glGetUniformLocation(thrusterProgramId, "uInnerColor")
        tOuterColor = GLES20.glGetUniformLocation(thrusterProgramId, "uOuterColor")
        tIntensity = GLES20.glGetUniformLocation(thrusterProgramId, "uIntensity")
    }

    fun release() {
        if (programId != 0) GLES20.glDeleteProgram(programId)
        if (thrusterProgramId != 0) GLES20.glDeleteProgram(thrusterProgramId)
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            error("GLSL compile error: $log")
        }
        return shader
    }

    private fun linkProgram(vertSrc: String, fragSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val status = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, status, 0)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        if (status[0] == 0) {
            val log = GLES20.glGetProgramInfoLog(prog)
            GLES20.glDeleteProgram(prog)
            error("GLSL link error: $log")
        }
        return prog
    }

    companion object {
        private const val VERTEX_SHADER = """
            precision highp float;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec2 aTexCoord;

            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;

            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec2 vTexCoord;

            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vWorldNormal = normalize((uModelMatrix * vec4(aNormal, 0.0)).xyz);
                vTexCoord = aTexCoord;
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;

            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec2 vTexCoord;

            uniform vec3 uCameraPos;
            uniform vec4 uBaseColor;
            uniform float uMetallic;
            uniform float uRoughness;
            uniform vec3 uEmissive;
            uniform vec3 uRimColor;
            uniform float uUseTexture;
            uniform sampler2D uBaseTexture;
            uniform float uPulsePhase;
            uniform float uHitFlash;

            const float PI = 3.14159265;

            float ggxDistribution(float ndh, float rough) {
                float a = rough * rough;
                float a2 = a * a;
                float d = (ndh * ndh) * (a2 - 1.0) + 1.0;
                return a2 / max(PI * d * d, 0.0008);
            }

            vec3 evalLight(
                vec3 L,
                vec3 lightColor,
                vec3 N,
                vec3 V,
                vec3 albedo,
                float metallic,
                float rough,
                vec3 F0
            ) {
                float ndl = max(dot(N, L), 0.0);
                if (ndl <= 0.0) return vec3(0.0);
                vec3 H = normalize(L + V);
                float ndh = max(dot(N, H), 0.0);
                float vdh = max(dot(V, H), 0.0);
                float ndv = max(dot(N, V), 0.001);

                float D = ggxDistribution(ndh, rough);
                float k = (rough + 1.0);
                k = (k * k) * 0.125;
                float gV = ndv / (ndv * (1.0 - k) + k);
                float gL = ndl / (ndl * (1.0 - k) + k);
                float G = gV * gL;

                vec3 F = F0 + (1.0 - F0) * pow(clamp(1.0 - vdh, 0.0, 1.0), 5.0);
                vec3 spec = (D * G * F) / max(4.0 * ndv * ndl, 0.001);
                vec3 kD = (vec3(1.0) - F) * (1.0 - metallic);
                return (kD * albedo / PI + spec) * lightColor * ndl;
            }

            void main() {
                vec3 N = normalize(vWorldNormal);
                vec3 V = normalize(uCameraPos - vWorldPos);

                vec4 texSample = uUseTexture > 0.5 ? texture2D(uBaseTexture, vTexCoord) : vec4(1.0);
                vec3 albedo = uBaseColor.rgb * texSample.rgb;
                float alpha = uBaseColor.a;

                float metal = clamp(uMetallic, 0.0, 1.0);
                float rough = clamp(uRoughness * (0.85 + 0.30 * (1.0 - texSample.r)), 0.08, 0.96);
                vec3 F0 = mix(vec3(0.045), albedo, metal);

                // Primary cosmic key light (upper-left-front) + cool nebula fill + engine rim light
                vec3 keyDir = normalize(vec3(-0.42, 0.55, 0.72));
                vec3 fillDir = normalize(vec3(0.62, -0.58, 0.52));
                vec3 backDir = normalize(vec3(0.0, 0.75, 0.45));

                vec3 Lo = vec3(0.0);
                Lo += evalLight(keyDir, vec3(2.45, 2.38, 2.26), N, V, albedo, metal, rough, F0);
                Lo += evalLight(fillDir, vec3(0.55, 0.92, 1.45), N, V, albedo, metal, rough, F0);
                Lo += evalLight(backDir, uRimColor * 1.15, N, V, albedo, metal, rough, F0);

                // Metallic horizon reflection + soft shadow hemisphere AO so hull depth stays sharp
                vec3 R = reflect(-V, N);
                float envBand = clamp(R.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 skyEnv = mix(vec3(0.05, 0.08, 0.18), vec3(0.45, 0.70, 0.96), envBand * envBand);
                float ndv = max(dot(N, V), 0.0);
                vec3 envSpec = skyEnv * mix(vec3(0.04), F0, metal) * (1.15 - rough * 0.72);
                vec3 ambient = albedo * mix(vec3(0.16, 0.20, 0.30), vec3(0.28, 0.34, 0.46), N.y * 0.5 + 0.5) * (1.0 - metal * 0.55);

                // Fresnel edge rim highlight keeps dark stealth ships crisp against black space
                float fresnelRim = pow(clamp(1.0 - ndv, 0.0, 1.0), 2.8);
                vec3 rimGlow = uRimColor * fresnelRim * 0.48;

                // Animated emissive energy core & sensor channels
                float pulse = 1.0 + 0.35 * sin(uPulsePhase);
                vec3 emissive = uEmissive * pulse;

                vec3 color = ambient + Lo + envSpec + rimGlow + emissive;

                // Tone map (ACES-lite) + hit flash
                color = color / (color + vec3(0.85));
                color = pow(clamp(color, 0.0, 1.0), vec3(0.90));
                color = mix(color, vec3(0.96, 0.99, 1.0), clamp(uHitFlash, 0.0, 0.85));

                gl_FragColor = vec4(color * alpha, alpha);
            }
        """

        private const val THRUSTER_VERTEX_SHADER = """
            precision highp float;
            attribute vec3 aPosition;
            uniform mat4 uMvpMatrix;
            varying float vAlong;

            void main() {
                vAlong = clamp(-aPosition.z, 0.0, 1.0);
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val THRUSTER_FRAGMENT_SHADER = """
            precision mediump float;
            varying float vAlong;
            uniform vec3 uInnerColor;
            uniform vec3 uOuterColor;
            uniform float uIntensity;

            void main() {
                float fade = pow(clamp(1.0 - vAlong, 0.0, 1.0), 1.35);
                vec3 col = mix(uInnerColor, uOuterColor, smoothstep(0.08, 0.72, vAlong));
                float alpha = clamp(fade * uIntensity * 0.88, 0.0, 0.92);
                gl_FragColor = vec4(col * alpha, alpha);
            }
        """
    }
}
