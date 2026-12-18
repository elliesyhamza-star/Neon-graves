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
    val uPointLightPos: Int
    val uPointLightColor: Int
    val uSpotDir: Int
    val uSecondaryLightPos: Int
    val uSecondaryLightColor: Int
    val uShininess: Int
    val uTime: Int
    val uSurfaceMode: Int // 0 = PBR solid, 1 = weathered wet/dry road, 2 = atmospheric sky dome, 3 = volumetric beam/glow, 4 = contact shadow decal
    val uSunDir: Int
    val uSunColor: Int
    val uSkyTopColor: Int
    val uSkyHorizonColor: Int
    val uRoughness: Int
    val uMetallic: Int
    val uRainWetness: Int
    val uLightningFlash: Int
    val uDamageWear: Int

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
            precision highp float;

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
            uniform vec3 uPointLightPos;
            uniform vec3 uPointLightColor;
            uniform vec3 uSpotDir;
            uniform vec3 uSecondaryLightPos;
            uniform vec3 uSecondaryLightColor;
            uniform float uShininess;
            uniform float uTime;
            uniform int uSurfaceMode;

            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uSkyTopColor;
            uniform vec3 uSkyHorizonColor;
            uniform float uRoughness;
            uniform float uMetallic;
            uniform float uRainWetness;
            uniform float uLightningFlash;
            uniform float uDamageWear;

            out vec4 fragColor;

            const float PI = 3.14159265;

            vec3 acesToneMap(vec3 x) {
                float a = 2.51;
                float b = 0.03;
                float c = 2.43;
                float d = 0.59;
                float e = 0.14;
                return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
            }

            float hash21(vec2 p) {
                p = fract(p * vec2(123.34, 456.21));
                p += dot(p, p + 45.32);
                return fract(p.x * p.y);
            }

            float valueNoise(vec2 p) {
                vec2 i = floor(p);
                vec2 f = fract(p);
                f = f * f * (3.0 - 2.0 * f);
                float a = hash21(i);
                float b = hash21(i + vec2(1.0, 0.0));
                float c = hash21(i + vec2(0.0, 1.0));
                float d = hash21(i + vec2(1.0, 1.0));
                return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
            }

            float fbmClouds(vec2 p) {
                float sum = 0.0;
                float amp = 0.5;
                for (int i = 0; i < 4; i++) {
                    sum += amp * valueNoise(p);
                    p = p * 2.04 + vec2(11.3, 5.7);
                    amp *= 0.5;
                }
                return sum;
            }

            // Cook-Torrance GGX PBR terms
            float distributionGGX(vec3 N, vec3 H, float roughness) {
                float a = roughness * roughness;
                float a2 = a * a;
                float NdotH = max(dot(N, H), 0.0);
                float denom = (NdotH * NdotH * (a2 - 1.0) + 1.0);
                return a2 / max(PI * denom * denom, 0.0001);
            }

            float geometrySchlickGGX(float NdotV, float roughness) {
                float r = roughness + 1.0;
                float k = (r * r) / 8.0;
                return NdotV / max(NdotV * (1.0 - k) + k, 0.0001);
            }

            float geometrySmith(vec3 N, vec3 V, vec3 L, float roughness) {
                return geometrySchlickGGX(max(dot(N, V), 0.0), roughness) *
                       geometrySchlickGGX(max(dot(N, L), 0.0), roughness);
            }

            vec3 fresnelSchlick(float cosTheta, vec3 F0) {
                return F0 + (1.0 - F0) * pow(clamp(1.0 - cosTheta, 0.0, 1.0), 5.0);
            }

            // Procedural environment reflection (sky zenith + horizon + cityscape silhouette + sun disc)
            vec3 sampleEnvironment(vec3 R, float roughness) {
                float up = clamp(R.y, 0.0, 1.0);
                vec3 sky = mix(uSkyHorizonColor, uSkyTopColor, pow(up, 0.55));
                float sunAlign = max(dot(R, normalize(uSunDir)), 0.0);
                float sunFocus = mix(24.0, 3.0, roughness);
                sky += uSunColor * pow(sunAlign, sunFocus) * 0.65;
                // Subtle horizon city silhouette darkening + warm window reflection glints
                float cityBand = smoothstep(0.18, -0.02, R.y);
                float winGlint = smoothstep(0.65, 0.95, sin(R.x * 38.0) * cos(R.z * 38.0)) * (1.0 - roughness);
                vec3 cityRefl = mix(vec3(0.05, 0.06, 0.08), vec3(0.95, 0.72, 0.42), winGlint * 0.45);
                return mix(sky, cityRefl, cityBand * 0.55) + vec3(0.65, 0.78, 0.98) * uLightningFlash * 0.45;
            }

            void main() {
                vec4 tex = texture(uTexture, vUv);
                float alphaOut = tex.a * uAlpha;
                if (alphaOut < 0.015) discard;

                // Soft ground contact shadow decals (natural ambient occlusion under cars/NPCs)
                if (uSurfaceMode == 4) {
                    fragColor = vec4(0.01, 0.015, 0.025, alphaOut * 0.62);
                    return;
                }

                vec3 baseColor = tex.rgb * uTintColor;

                // Volumetric headlight cones, beams & particles
                if (uSurfaceMode == 3) {
                    vec3 glowCol = acesToneMap(baseColor * uEmissive);
                    fragColor = vec4(glowCol, alphaOut);
                    return;
                }

                // Realistic layered sky dome with dynamic clouds, sun/moon halo & storm lightning
                if (uSurfaceMode == 2) {
                    vec3 dir = normalize(vWorldPos - uCameraPos);
                    float elev = clamp(dir.y, -0.05, 1.0);
                    vec3 skyGrad = mix(uSkyHorizonColor, uSkyTopColor, pow(clamp(elev, 0.0, 1.0), 0.52));

                    // Sun / Moon atmospheric disc
                    float sunDot = max(dot(dir, normalize(uSunDir)), 0.0);
                    float sunHalo = pow(sunDot, 16.0) * 0.45 + pow(sunDot, 220.0) * 1.45;
                    skyGrad += uSunColor * sunHalo;

                    // Drifting volumetric-style cloud layers
                    vec2 cloudUv = dir.xz / max(abs(dir.y) + 0.18, 0.18) * 1.45 + vec2(uTime * 0.014, uTime * 0.008);
                    float clouds = fbmClouds(cloudUv);
                    float cloudMask = smoothstep(0.42 - uRainWetness * 0.14, 0.78, clouds) * smoothstep(-0.02, 0.25, elev);
                    vec3 cloudDark = mix(uSkyTopColor * 0.55, vec3(0.08, 0.09, 0.13), uRainWetness * 0.7);
                    vec3 cloudLit = mix(uSkyHorizonColor * 1.12, uSunColor * 0.85, pow(sunDot, 3.0)) + vec3(0.7, 0.8, 1.0) * uLightningFlash * 0.85;
                    vec3 cloudColor = mix(cloudDark, cloudLit, clamp(0.35 + (1.0 - clouds) * 0.65, 0.0, 1.0));

                    vec3 finalSky = mix(skyGrad, cloudColor, cloudMask * (0.58 + uRainWetness * 0.34));
                    // Blend night stars faintly in clear darkness
                    float nightAmt = clamp(1.0 - dot(uSkyHorizonColor, vec3(0.33)) * 1.9, 0.0, 1.0) * (1.0 - cloudMask * 0.9);
                    finalSky += tex.rgb * 0.25 * nightAmt;
                    finalSky += vec3(0.55, 0.68, 0.95) * uLightningFlash * 0.35;
                    fragColor = vec4(acesToneMap(finalSky), 1.0);
                    return;
                }

                vec3 N = normalize(vNormal);
                vec3 V = normalize(uCameraPos - vWorldPos);

                // Realistic vehicle damage & road grime/dirt wear
                if (uDamageWear > 0.01) {
                    float scratch = valueNoise(vUv * 22.0);
                    float dirtMask = smoothstep(0.42, 0.78, valueNoise(vWorldPos.xz * 1.6 + vUv * 6.0)) * uDamageWear;
                    float edgeScuff = smoothstep(0.70, 0.88, scratch) * uDamageWear;
                    baseColor = mix(baseColor, vec3(0.14, 0.12, 0.10), dirtMask * 0.72);
                    baseColor = mix(baseColor, vec3(0.38, 0.39, 0.42), edgeScuff * 0.55);
                }

                float localRoughness = clamp(uRoughness + uDamageWear * 0.32, 0.04, 0.96);
                float localMetallic = uMetallic;

                // Micro-normal surface relief & wet puddle mapping
                float puddleFactor = 0.0;
                if (uSurfaceMode == 1) {
                    float puddleNoise = valueNoise(vWorldPos.xz * 0.09);
                    puddleFactor = smoothstep(0.44 - uRainWetness * 0.26, 0.70, puddleNoise) * clamp(0.25 + uRainWetness * 0.75, 0.0, 1.0);
                    float ripple1 = sin(vWorldPos.x * 1.8 + uTime * 4.2) * cos(vWorldPos.z * 1.8 - uTime * 3.5);
                    float grain = (valueNoise(vWorldPos.xz * 1.4) - 0.5) * 0.06;
                    N = normalize(N + vec3(ripple1 * 0.018 * puddleFactor + grain * (1.0 - puddleFactor), 0.0, -ripple1 * 0.018 * puddleFactor + grain * (1.0 - puddleFactor)));
                    // Wet puddles darken porous asphalt & turn mirror-smooth
                    baseColor *= mix(1.0, 0.56, puddleFactor);
                    localRoughness = mix(0.84, 0.09, puddleFactor);
                    localMetallic = mix(0.02, 0.22, puddleFactor);
                } else {
                    float microBump = (valueNoise(vUv * 18.0) - 0.5) * 0.03 * localRoughness;
                    N = normalize(N + vec3(microBump, 0.0, -microBump));
                }

                float NdotV = max(dot(N, V), 0.001);
                vec3 F0 = mix(vec3(0.04), baseColor, localMetallic);

                // 1. Directional Sun / Moon PBR Lighting
                vec3 L = normalize(uSunDir);
                vec3 H = normalize(L + V);
                float NdotL = max(dot(N, L), 0.0);
                float NDF = distributionGGX(N, H, localRoughness);
                float G = geometrySmith(N, V, L, localRoughness);
                vec3 F = fresnelSchlick(max(dot(H, V), 0.0), F0);
                vec3 kS = F;
                vec3 kD = (vec3(1.0) - kS) * (1.0 - localMetallic);
                vec3 specSun = (NDF * G * F) / max(4.0 * NdotV * NdotL, 0.001);
                vec3 directSun = (kD * baseColor / PI + specSun) * uSunColor * NdotL;

                // 2. Vehicle / Player Warm Projector Headlights + Spotlight Cone
                vec3 toP1 = uPointLightPos - vWorldPos;
                float d1 = length(toP1);
                float atten1 = 1.0 / (1.0 + 0.020 * d1 + 0.0045 * d1 * d1);
                vec3 PL1 = toP1 / max(d1, 0.001);
                float spotCos = dot(-PL1, normalize(uSpotDir));
                float spotCone = smoothstep(0.42, 0.90, spotCos);
                float p1Diff = max(dot(N, PL1), 0.0);
                vec3 H1 = normalize(PL1 + V);
                float p1Spec = distributionGGX(N, H1, localRoughness) * 0.28;
                vec3 light1 = (baseColor * p1Diff * 0.85 + vec3(1.0, 0.96, 0.88) * p1Spec) * uPointLightColor * atten1 * (0.45 + 2.35 * spotCone);

                // 3. Secondary Local Accent / Beacon Light
                vec3 toP2 = uSecondaryLightPos - vWorldPos;
                float d2 = length(toP2);
                float atten2 = 1.0 / (1.0 + 0.028 * d2 + 0.006 * d2 * d2);
                vec3 PL2 = toP2 / max(d2, 0.001);
                float p2Diff = max(dot(N, PL2), 0.0);
                vec3 light2 = baseColor * p2Diff * uSecondaryLightColor * atten2 * 1.15;

                // 4. Procedural Avenue Streetlamp Sodium/LED Illumination Grid (48m blocks)
                vec2 cellPos = mod(vWorldPos.xz + 24.0, 48.0) - 24.0;
                vec2 cellIdx = floor((vWorldPos.xz + 24.0) / 48.0);
                vec3 lampPos = vec3(vWorldPos.x - cellPos.x + 6.0, 6.4, vWorldPos.z - cellPos.y + 7.0);
                vec3 toLamp = lampPos - vWorldPos;
                float dLamp = length(toLamp);
                float attenLamp = 1.0 / (1.0 + 0.045 * dLamp + 0.011 * dLamp * dLamp);
                vec3 LL = toLamp / max(dLamp, 0.001);
                float lampDiff = max(dot(N, LL), 0.0);
                float lampSpec = pow(max(dot(N, normalize(LL + V)), 0.0), mix(96.0, 12.0, localRoughness)) * 0.35;
                bool warmSodium = mod(cellIdx.x + cellIdx.y, 2.0) < 0.5;
                vec3 lampCol = warmSodium ? vec3(1.0, 0.76, 0.44) : vec3(0.76, 0.88, 1.0);
                vec3 streetLamp = (baseColor * lampDiff * 0.78 + lampCol * lampSpec) * lampCol * attenLamp * 1.30;

                // 5. Hemispheric Global Illumination & Canyon Ambient Bounce
                float hemi = N.y * 0.5 + 0.5;
                vec3 skyBounce = mix(uSkyHorizonColor, uSkyTopColor, 0.45) * 0.48;
                vec3 groundBounce = vec3(0.14, 0.13, 0.15) + uSkyHorizonColor * 0.12;
                float streetOcclusion = mix(0.68, 1.0, clamp(vWorldPos.y / 14.0, 0.0, 1.0));
                vec3 giAmbient = baseColor * mix(groundBounce, skyBounce, hemi) * streetOcclusion;

                // 6. Image-Based Environment Reflection (Car paint clearcoat, glass, wet roads)
                vec3 R = reflect(-V, N);
                vec3 envColor = sampleEnvironment(R, localRoughness);
                vec3 envFresnel = fresnelSchlick(NdotV, F0);
                vec3 reflections = envColor * envFresnel * (1.0 - localRoughness * 0.82) * 1.25;

                // Animated rain ripple rings on wet puddles
                if (uSurfaceMode == 1 && uRainWetness > 0.15) {
                    vec2 gridUv = floor(vWorldPos.xz * 1.1);
                    float cellRnd = hash21(gridUv);
                    float dropPhase = fract(uTime * 1.65 + cellRnd * 6.0);
                    vec2 local = fract(vWorldPos.xz * 1.1) - 0.5;
                    float ringDist = abs(length(local) - dropPhase * 0.42);
                    float ringSpark = smoothstep(0.042, 0.0, ringDist) * (1.0 - dropPhase) * step(0.66, cellRnd);
                    reflections += vec3(0.75, 0.84, 0.92) * ringSpark * uRainWetness * puddleFactor * 0.55;
                }

                // Subtle restrained emissive (windows, headlights, brake lights, signs)
                float texLum = dot(tex.rgb, vec3(0.299, 0.587, 0.114));
                vec3 emissiveTerm = baseColor * uEmissive * (0.35 + 0.75 * texLum);

                vec3 litColor = giAmbient + directSun + light1 + light2 + streetLamp + reflections + emissiveTerm;
                litColor += baseColor * vec3(0.55, 0.65, 0.85) * uLightningFlash * 0.55;

                // Grounded atmospheric horizon fog & height mist
                float dist = length(uCameraPos - vWorldPos);
                float heightMist = exp(-max(vWorldPos.y, 0.0) * 0.032) * (0.35 + uRainWetness * 0.45);
                float fogFactor = clamp(exp(-pow(dist * uFogDensity, 1.42)), 0.0, 1.0);
                vec3 horizonFog = mix(uFogColor, uSkyHorizonColor * 0.85, 0.55 + heightMist * 0.25);
                vec3 finalColor = mix(horizonFog, litColor, fogFactor);

                finalColor = acesToneMap(finalColor + (hash21(gl_FragCoord.xy) - 0.5) * 0.006);
                fragColor = vec4(finalColor, alphaOut);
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
        uPointLightPos = GLES30.glGetUniformLocation(programId, "uPointLightPos")
        uPointLightColor = GLES30.glGetUniformLocation(programId, "uPointLightColor")
        uSpotDir = GLES30.glGetUniformLocation(programId, "uSpotDir")
        uSecondaryLightPos = GLES30.glGetUniformLocation(programId, "uSecondaryLightPos")
        uSecondaryLightColor = GLES30.glGetUniformLocation(programId, "uSecondaryLightColor")
        uShininess = GLES30.glGetUniformLocation(programId, "uShininess")
        uTime = GLES30.glGetUniformLocation(programId, "uTime")
        uSurfaceMode = GLES30.glGetUniformLocation(programId, "uSurfaceMode")
        uSunDir = GLES30.glGetUniformLocation(programId, "uSunDir")
        uSunColor = GLES30.glGetUniformLocation(programId, "uSunColor")
        uSkyTopColor = GLES30.glGetUniformLocation(programId, "uSkyTopColor")
        uSkyHorizonColor = GLES30.glGetUniformLocation(programId, "uSkyHorizonColor")
        uRoughness = GLES30.glGetUniformLocation(programId, "uRoughness")
        uMetallic = GLES30.glGetUniformLocation(programId, "uMetallic")
        uRainWetness = GLES30.glGetUniformLocation(programId, "uRainWetness")
        uLightningFlash = GLES30.glGetUniformLocation(programId, "uLightningFlash")
        uDamageWear = GLES30.glGetUniformLocation(programId, "uDamageWear")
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
