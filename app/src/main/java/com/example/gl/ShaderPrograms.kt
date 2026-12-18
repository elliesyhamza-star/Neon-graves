package com.example.gl

import android.opengl.GLES30

class LitShaderProgram {
    val programId: Int
    val uMvp: Int
    val uModel: Int
    val uCameraPos: Int
    val uTexture: Int
    val uTintColor: Int
    val uEmissive: Int
    val uFogColor: Int
    val uFogDensity: Int
    val uUvScale: Int
    val uAlpha: Int

    init {
        val vs = """
            #version 300 es
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec2 aUv;

            uniform mat4 uMvp;
            uniform mat4 uModel;
            uniform vec2 uUvScale;

            out vec3 vWorldPos;
            out vec3 vNormal;
            out vec2 vUv;

            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = mat3(uModel) * aNormal;
                vUv = aUv * uUvScale;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """.trimIndent()

        val fs = """
            #version 300 es
            precision mediump float;

            in vec3 vWorldPos;
            in vec3 vNormal;
            in vec2 vUv;

            uniform sampler2D uTexture;
            uniform vec3 uCameraPos;
            uniform vec3 uTintColor;
            uniform float uEmissive;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uAlpha;

            out vec4 fragColor;

            void main() {
                vec4 tex = texture(uTexture, vUv);
                vec3 baseColor = tex.rgb * uTintColor;

                vec3 N = normalize(vNormal);
                vec3 L = normalize(vec3(0.45, 0.85, 0.35));
                vec3 V = normalize(uCameraPos - vWorldPos);
                vec3 H = normalize(L + V);

                float diff = max(dot(N, L), 0.0);
                float rim = pow(1.0 - max(dot(N, V), 0.0), 2.5);
                float spec = pow(max(dot(N, H), 0.0), 28.0);

                // Cyberpunk ambient + directional moonlight + cyan/magenta rim bounce
                vec3 ambient = baseColor * vec3(0.42, 0.44, 0.56);
                vec3 diffuse = baseColor * diff * 0.65;
                vec3 neonRim = rim * vec3(0.10, 0.45, 0.65) * 0.35;
                vec3 specular = vec3(0.75, 0.90, 1.0) * spec * 0.35;

                // Emissive boost makes windows, signs, and neon strips pop
                vec3 litColor = ambient + diffuse + neonRim + specular + baseColor * uEmissive;

                float dist = length(uCameraPos - vWorldPos);
                float fogFactor = clamp(exp(-pow(dist * uFogDensity, 1.55)), 0.0, 1.0);
                vec3 finalColor = mix(uFogColor, litColor, fogFactor);

                fragColor = vec4(finalColor, uAlpha * tex.a);
            }
        """.trimIndent()

        programId = linkProgram(vs, fs)
        uMvp = GLES30.glGetUniformLocation(programId, "uMvp")
        uModel = GLES30.glGetUniformLocation(programId, "uModel")
        uCameraPos = GLES30.glGetUniformLocation(programId, "uCameraPos")
        uTexture = GLES30.glGetUniformLocation(programId, "uTexture")
        uTintColor = GLES30.glGetUniformLocation(programId, "uTintColor")
        uEmissive = GLES30.glGetUniformLocation(programId, "uEmissive")
        uFogColor = GLES30.glGetUniformLocation(programId, "uFogColor")
        uFogDensity = GLES30.glGetUniformLocation(programId, "uFogDensity")
        uUvScale = GLES30.glGetUniformLocation(programId, "uUvScale")
        uAlpha = GLES30.glGetUniformLocation(programId, "uAlpha")
    }

    companion object {
        fun linkProgram(vsSource: String, fsSource: String): Int {
            val vs = compileShader(GLES30.GL_VERTEX_SHADER, vsSource)
            val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fsSource)
            val prog = GLES30.glCreateProgram()
            GLES30.glAttachShader(prog, vs)
            GLES30.glAttachShader(prog, fs)
            GLES30.glLinkProgram(prog)
            GLES30.glDeleteShader(vs)
            GLES30.glDeleteShader(fs)
            return prog
        }

        private fun compileShader(type: Int, source: String): Int {
            val shader = GLES30.glCreateShader(type)
            GLES30.glShaderSource(shader, source)
            GLES30.glCompileShader(shader)
            return shader
        }
    }
}
