#include <jni.h>
#include <GLES3/gl3.h>
#include <android/log.h>
#include <cmath>
#include <vector>
#include <algorithm>
#include <cstring>

#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, "ROTW_NATIVE", __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, "ROTW_NATIVE", __VA_ARGS__)

namespace {

constexpr float kPi = 3.14159265358979323846f;
constexpr float kArenaRadius = 380.0f;
constexpr int kTotalGates = 18;
constexpr int kMaxAI = 10;

struct Vec3 {
    float x, y, z;
    Vec3 operator+(const Vec3& o) const { return {x + o.x, y + o.y, z + o.z}; }
    Vec3 operator-(const Vec3& o) const { return {x - o.x, y - o.y, z - o.z}; }
    Vec3 operator*(float s) const { return {x * s, y * s, z * s}; }
};

inline float len3(const Vec3& v) { return std::sqrt(v.x * v.x + v.y * v.y + v.z * v.z); }
inline Vec3 norm3(const Vec3& v) {
    float l = len3(v);
    return l > 1e-5f ? Vec3{v.x / l, v.y / l, v.z / l} : Vec3{0, 0, 1};
}
inline Vec3 cross3(const Vec3& a, const Vec3& b) {
    return {a.y * b.z - a.z * b.y, a.z * b.x - a.x * b.z, a.x * b.y - a.y * b.x};
}
inline float dot3(const Vec3& a, const Vec3& b) { return a.x * b.x + a.y * b.y + a.z * b.z; }

struct Mat4 {
    float m[16];
    static Mat4 identity() {
        Mat4 r{};
        r.m[0] = r.m[5] = r.m[10] = r.m[15] = 1.0f;
        return r;
    }
    static Mat4 mul(const Mat4& a, const Mat4& b) {
        Mat4 r{};
        for (int c = 0; c < 4; ++c) {
            for (int row = 0; row < 4; ++row) {
                r.m[c * 4 + row] =
                    a.m[0 * 4 + row] * b.m[c * 4 + 0] +
                    a.m[1 * 4 + row] * b.m[c * 4 + 1] +
                    a.m[2 * 4 + row] * b.m[c * 4 + 2] +
                    a.m[3 * 4 + row] * b.m[c * 4 + 3];
            }
        }
        return r;
    }
    static Mat4 translate(float x, float y, float z) {
        Mat4 r = identity();
        r.m[12] = x; r.m[13] = y; r.m[14] = z;
        return r;
    }
    static Mat4 scale(float x, float y, float z) {
        Mat4 r{};
        r.m[0] = x; r.m[5] = y; r.m[10] = z; r.m[15] = 1.0f;
        return r;
    }
    static Mat4 rotY(float a) {
        Mat4 r = identity();
        float c = std::cos(a), s = std::sin(a);
        r.m[0] = c;  r.m[8] = s;
        r.m[2] = -s; r.m[10] = c;
        return r;
    }
    static Mat4 rotX(float a) {
        Mat4 r = identity();
        float c = std::cos(a), s = std::sin(a);
        r.m[5] = c; r.m[9] = -s;
        r.m[6] = s; r.m[10] = c;
        return r;
    }
    static Mat4 rotZ(float a) {
        Mat4 r = identity();
        float c = std::cos(a), s = std::sin(a);
        r.m[0] = c; r.m[4] = -s;
        r.m[1] = s; r.m[5] = c;
        return r;
    }
    static Mat4 perspective(float fovRad, float aspect, float zn, float zf) {
        Mat4 r{};
        float f = 1.0f / std::tan(fovRad * 0.5f);
        r.m[0] = f / (aspect > 0.01f ? aspect : 1.0f);
        r.m[5] = f;
        r.m[10] = (zf + zn) / (zn - zf);
        r.m[11] = -1.0f;
        r.m[14] = (2.0f * zf * zn) / (zn - zf);
        return r;
    }
    static Mat4 lookAt(const Vec3& eye, const Vec3& target, const Vec3& up) {
        Vec3 f = norm3(target - eye);
        Vec3 s = norm3(cross3(f, up));
        Vec3 u = cross3(s, f);
        Mat4 r = identity();
        r.m[0] = s.x; r.m[4] = s.y; r.m[8]  = s.z;
        r.m[1] = u.x; r.m[5] = u.y; r.m[9]  = u.z;
        r.m[2] = -f.x; r.m[6] = -f.y; r.m[10] = -f.z;
        r.m[12] = -dot3(s, eye);
        r.m[13] = -dot3(u, eye);
        r.m[14] = dot3(f, eye);
        return r;
    }
};

struct Color3 { float r, g, b; };

// 6 real bird species with authentic proportions & natural plumage palettes
struct BirdSpec {
    float wingSpan;
    float wingChord;
    float bodyLen;
    float headScale;
    float tailLen;
    Color3 body;
    Color3 belly;
    Color3 wingTip;
    Color3 head;
    Color3 beak;
};

static const BirdSpec kBirds[6] = {
    // 0: Peregrine Falcon
    {1.05f, 0.90f, 1.00f, 0.95f, 1.00f, {0.26f, 0.30f, 0.36f}, {0.88f, 0.85f, 0.78f}, {0.14f, 0.16f, 0.20f}, {0.18f, 0.20f, 0.25f}, {0.92f, 0.72f, 0.18f}},
    // 1: Golden Eagle
    {1.32f, 1.15f, 1.16f, 1.05f, 1.18f, {0.36f, 0.23f, 0.12f}, {0.28f, 0.18f, 0.09f}, {0.18f, 0.12f, 0.07f}, {0.68f, 0.50f, 0.24f}, {0.85f, 0.68f, 0.22f}},
    // 2: Eurasian Sparrowhawk
    {0.88f, 0.84f, 0.86f, 0.88f, 1.15f, {0.34f, 0.38f, 0.42f}, {0.78f, 0.52f, 0.36f}, {0.20f, 0.22f, 0.25f}, {0.30f, 0.33f, 0.38f}, {0.88f, 0.72f, 0.22f}},
    // 3: Common Kestrel
    {0.92f, 0.80f, 0.90f, 0.90f, 1.25f, {0.64f, 0.34f, 0.20f}, {0.90f, 0.82f, 0.68f}, {0.16f, 0.16f, 0.18f}, {0.42f, 0.46f, 0.52f}, {0.86f, 0.68f, 0.20f}},
    // 4: Bald Eagle
    {1.36f, 1.20f, 1.20f, 1.10f, 1.08f, {0.20f, 0.14f, 0.10f}, {0.18f, 0.12f, 0.09f}, {0.12f, 0.09f, 0.07f}, {0.95f, 0.95f, 0.96f}, {0.96f, 0.76f, 0.12f}},
    // 5: Snowy Owl
    {1.22f, 1.25f, 1.06f, 1.32f, 0.86f, {0.93f, 0.94f, 0.96f}, {0.96f, 0.97f, 0.98f}, {0.68f, 0.71f, 0.76f}, {0.96f, 0.97f, 0.98f}, {0.20f, 0.22f, 0.26f}}
};

// 10 cities: sky top, horizon, ground, accent
struct CityPalette {
    Color3 skyTop;
    Color3 skyHor;
    Color3 ground;
    Color3 accent;
};

static const CityPalette kCities[10] = {
    {{0.12f, 0.34f, 0.68f}, {0.88f, 0.76f, 0.62f}, {0.72f, 0.64f, 0.54f}, {0.86f, 0.38f, 0.22f}}, // 0 Barcelona
    {{0.16f, 0.38f, 0.72f}, {0.92f, 0.78f, 0.58f}, {0.68f, 0.60f, 0.48f}, {0.82f, 0.24f, 0.20f}}, // 1 Madrid
    {{0.18f, 0.40f, 0.74f}, {0.95f, 0.82f, 0.60f}, {0.80f, 0.68f, 0.48f}, {0.86f, 0.66f, 0.26f}}, // 2 Giza
    {{0.14f, 0.36f, 0.66f}, {0.90f, 0.74f, 0.54f}, {0.66f, 0.58f, 0.46f}, {0.76f, 0.54f, 0.28f}}, // 3 Cairo
    {{0.08f, 0.38f, 0.74f}, {0.78f, 0.88f, 0.96f}, {0.58f, 0.66f, 0.64f}, {0.16f, 0.62f, 0.84f}}, // 4 Alexandria
    {{0.16f, 0.36f, 0.70f}, {0.96f, 0.68f, 0.52f}, {0.54f, 0.52f, 0.50f}, {0.92f, 0.44f, 0.32f}}, // 5 Los Angeles
    {{0.14f, 0.40f, 0.74f}, {0.92f, 0.80f, 0.66f}, {0.66f, 0.58f, 0.48f}, {0.78f, 0.42f, 0.28f}}, // 6 Rome
    {{0.08f, 0.16f, 0.38f}, {0.74f, 0.48f, 0.68f}, {0.24f, 0.26f, 0.34f}, {0.94f, 0.24f, 0.52f}}, // 7 Tokyo
    {{0.10f, 0.24f, 0.52f}, {0.72f, 0.76f, 0.90f}, {0.32f, 0.36f, 0.42f}, {0.20f, 0.74f, 0.88f}}, // 8 Seoul
    {{0.16f, 0.42f, 0.72f}, {0.84f, 0.88f, 0.92f}, {0.48f, 0.54f, 0.52f}, {0.84f, 0.26f, 0.18f}}  // 9 San Francisco
};

static const Color3 kHatColors[11] = {
    {0,0,0},
    {0.24f,0.18f,0.12f}, {0.92f,0.88f,0.80f}, {0.10f,0.10f,0.12f}, {0.82f,0.18f,0.18f}, {0.96f,0.78f,0.18f},
    {0.46f,0.28f,0.14f}, {0.18f,0.44f,0.34f}, {0.48f,0.52f,0.58f}, {0.86f,0.72f,0.38f}, {0.16f,0.28f,0.56f}
};
static const Color3 kScarfColors[6] = {
    {0,0,0},
    {0.84f,0.16f,0.18f}, {0.94f,0.72f,0.16f}, {0.16f,0.62f,0.92f}, {0.16f,0.68f,0.38f}, {0.16f,0.18f,0.28f}
};
static const Color3 kGlassColors[11] = {
    {0,0,0},
    {0.10f,0.12f,0.16f}, {0.12f,0.84f,0.94f}, {0.88f,0.70f,0.20f}, {0.92f,0.32f,0.14f}, {0.22f,0.48f,0.88f},
    {0.18f,0.14f,0.12f}, {0.88f,0.22f,0.78f}, {0.32f,0.38f,0.44f}, {0.72f,0.54f,0.28f}, {0.88f,0.92f,0.98f}
};

struct Gate { Vec3 pos; float yaw; };
struct PowerUp { Vec3 pos; int type; bool active; float respawn; };
struct AIRacer {
    Vec3 pos;
    float yaw;
    float bank;
    float baseSpeed;
    float weavePhase;
    float mistakeTimer;
    float mistakeOffset;
    int gateIdx;
    int birdId;
    Color3 tint;
};

struct RemotePlayer {
    Vec3 pos;
    float yaw;
    int birdId;
};

struct EngineState {
    bool glReady = false;
    int width = 1, height = 1;
    GLuint prog = 0;
    GLint locMvp = -1, locModel = -1, locColor = -1, locFogColor = -1, locSunDir = -1, locUnlit = -1;
    GLuint cubeVao = 0, cubeVbo = 0, cubeCount = 0;
    GLuint ringVao = 0, ringVbo = 0, ringCount = 0;
    GLuint discVao = 0, discVbo = 0, discCount = 0;

    int mode = 0; // 0 = menu scenic, 1 = customize 360 turntable, 2 = race
    int cityId = 2; // Giza default
    int stageId = 0; // 0..2
    int difficulty = 1; // 0 easy, 1 medium, 2 hard, 3 legend
    int cpuCount = 6; // 0..10
    int qualityTier = 2; // 0 low, 1 med, 2 high, 3 ultra

    int birdId = 0;
    int hatId = 0;
    int scarfId = 0;
    int glassesId = 0;

    float timeSec = 0.0f;
    float customSpin = 0.35f;
    float customSpinVel = 0.0f;

    // Input
    float steerX = 0.0f, steerY = 0.0f;
    float steerXSmooth = 0.0f, steerYSmooth = 0.0f;
    bool turboHeld = false;
    bool brakeHeld = false;
    float camYawOffset = 0.0f;
    float camPitchOffset = 0.0f;

    // Player physics
    Vec3 pos{0, 48, 0};
    Vec3 prevPos{0, 48, 0};
    float yaw = 0.0f, pitch = 0.0f, bank = 0.0f;
    float speed = 30.0f;
    float measuredSpeedKmh = 0.0f;
    float fuel = 100.0f;
    bool turboLocked = false;
    float rollTimer = 0.0f, rollBoost = 0.0f, rollCooldown = 0.0f;
    float shieldTimer = 0.0f, boostTimer = 0.0f, magnetTimer = 0.0f;
    float energyBonus = 0.0f;
    int gateIdx = 0;
    int coinsCollected = 0;
    float raceTime = 0.0f;
    int rank = 1;
    bool finished = false;
    float hitFlash = 0.0f;
    float borderWarn = 0.0f;

    std::vector<Gate> gates;
    std::vector<PowerUp> powerUps;
    std::vector<AIRacer> ai;
    std::vector<RemotePlayer> remotes;
    std::vector<Vec3> buildings;
    std::vector<Vec3> buildingScales;
};

static EngineState g;

GLuint compileShader(GLenum type, const char* src) {
    GLuint s = glCreateShader(type);
    glShaderSource(s, 1, &src, nullptr);
    glCompileShader(s);
    GLint ok = 0;
    glGetShaderiv(s, GL_COMPILE_STATUS, &ok);
    if (!ok) {
        char buf[512];
        glGetShaderInfoLog(s, sizeof(buf), nullptr, buf);
        LOGE("Shader compile error: %s", buf);
    }
    return s;
}

void buildUnitCube() {
    static const float v[] = {
        // pos(3), normal(3)
        // Front (+Z)
        -0.5f,-0.5f, 0.5f,  0,0,1,  0.5f,-0.5f, 0.5f,  0,0,1,  0.5f, 0.5f, 0.5f,  0,0,1,
        -0.5f,-0.5f, 0.5f,  0,0,1,  0.5f, 0.5f, 0.5f,  0,0,1, -0.5f, 0.5f, 0.5f,  0,0,1,
        // Back (-Z)
         0.5f,-0.5f,-0.5f,  0,0,-1,-0.5f,-0.5f,-0.5f,  0,0,-1,-0.5f, 0.5f,-0.5f,  0,0,-1,
         0.5f,-0.5f,-0.5f,  0,0,-1,-0.5f, 0.5f,-0.5f,  0,0,-1, 0.5f, 0.5f,-0.5f,  0,0,-1,
        // Left (-X)
        -0.5f,-0.5f,-0.5f, -1,0,0, -0.5f,-0.5f, 0.5f, -1,0,0, -0.5f, 0.5f, 0.5f, -1,0,0,
        -0.5f,-0.5f,-0.5f, -1,0,0, -0.5f, 0.5f, 0.5f, -1,0,0, -0.5f, 0.5f,-0.5f, -1,0,0,
        // Right (+X)
         0.5f,-0.5f, 0.5f,  1,0,0,  0.5f,-0.5f,-0.5f,  1,0,0,  0.5f, 0.5f,-0.5f,  1,0,0,
         0.5f,-0.5f, 0.5f,  1,0,0,  0.5f, 0.5f,-0.5f,  1,0,0,  0.5f, 0.5f, 0.5f,  1,0,0,
        // Top (+Y)
        -0.5f, 0.5f, 0.5f,  0,1,0,  0.5f, 0.5f, 0.5f,  0,1,0,  0.5f, 0.5f,-0.5f,  0,1,0,
        -0.5f, 0.5f, 0.5f,  0,1,0,  0.5f, 0.5f,-0.5f,  0,1,0, -0.5f, 0.5f,-0.5f,  0,1,0,
        // Bottom (-Y)
        -0.5f,-0.5f,-0.5f,  0,-1,0, 0.5f,-0.5f,-0.5f,  0,-1,0, 0.5f,-0.5f, 0.5f,  0,-1,0,
        -0.5f,-0.5f,-0.5f,  0,-1,0, 0.5f,-0.5f, 0.5f,  0,-1,0,-0.5f,-0.5f, 0.5f,  0,-1,0
    };
    g.cubeCount = 36;
    glGenVertexArrays(1, &g.cubeVao);
    glGenBuffers(1, &g.cubeVbo);
    glBindVertexArray(g.cubeVao);
    glBindBuffer(GL_ARRAY_BUFFER, g.cubeVbo);
    glBufferData(GL_ARRAY_BUFFER, sizeof(v), v, GL_STATIC_DRAW);
    glEnableVertexAttribArray(0);
    glVertexAttribPointer(0, 3, GL_FLOAT, GL_FALSE, 6 * sizeof(float), (void*)0);
    glEnableVertexAttribArray(1);
    glVertexAttribPointer(1, 3, GL_FLOAT, GL_FALSE, 6 * sizeof(float), (void*)(3 * sizeof(float)));
}

void buildRing() {
    std::vector<float> v;
    const int segs = 28;
    const float R = 1.0f, r = 0.085f;
    for (int i = 0; i < segs; ++i) {
        float a0 = (i / (float)segs) * 2.0f * kPi;
        float a1 = ((i + 1) / (float)segs) * 2.0f * kPi;
        float c0 = std::cos(a0), s0 = std::sin(a0);
        float c1 = std::cos(a1), s1 = std::sin(a1);
        float px0 = c0 * (R - r), py0 = s0 * (R - r);
        float px1 = c0 * (R + r), py1 = s0 * (R + r);
        float px2 = c1 * (R + r), py2 = s1 * (R + r);
        float px3 = c1 * (R - r), py3 = s1 * (R - r);
        auto push = [&](float x, float y, float z, float nx, float ny, float nz) {
            v.push_back(x); v.push_back(y); v.push_back(z);
            v.push_back(nx); v.push_back(ny); v.push_back(nz);
        };
        push(px0, py0, 0, c0, s0, 1); push(px1, py1, 0, c0, s0, 1); push(px2, py2, 0, c1, s1, 1);
        push(px0, py0, 0, c0, s0, 1); push(px2, py2, 0, c1, s1, 1); push(px3, py3, 0, c1, s1, 1);
    }
    g.ringCount = (GLuint)(v.size() / 6);
    glGenVertexArrays(1, &g.ringVao);
    glGenBuffers(1, &g.ringVbo);
    glBindVertexArray(g.ringVao);
    glBindBuffer(GL_ARRAY_BUFFER, g.ringVbo);
    glBufferData(GL_ARRAY_BUFFER, v.size() * sizeof(float), v.data(), GL_STATIC_DRAW);
    glEnableVertexAttribArray(0);
    glVertexAttribPointer(0, 3, GL_FLOAT, GL_FALSE, 6 * sizeof(float), (void*)0);
    glEnableVertexAttribArray(1);
    glVertexAttribPointer(1, 3, GL_FLOAT, GL_FALSE, 6 * sizeof(float), (void*)(3 * sizeof(float)));
}

void buildDisc() {
    std::vector<float> v;
    const int segs = 36;
    for (int i = 0; i < segs; ++i) {
        float a0 = (i / (float)segs) * 2.0f * kPi;
        float a1 = ((i + 1) / (float)segs) * 2.0f * kPi;
        v.insert(v.end(), {0, 0, 0, 0, 1, 0});
        v.insert(v.end(), {std::cos(a0), 0, std::sin(a0), 0, 1, 0});
        v.insert(v.end(), {std::cos(a1), 0, std::sin(a1), 0, 1, 0});
    }
    g.discCount = (GLuint)(v.size() / 6);
    glGenVertexArrays(1, &g.discVao);
    glGenBuffers(1, &g.discVbo);
    glBindVertexArray(g.discVao);
    glBindBuffer(GL_ARRAY_BUFFER, g.discVbo);
    glBufferData(GL_ARRAY_BUFFER, v.size() * sizeof(float), v.data(), GL_STATIC_DRAW);
    glEnableVertexAttribArray(0);
    glVertexAttribPointer(0, 3, GL_FLOAT, GL_FALSE, 6 * sizeof(float), (void*)0);
    glEnableVertexAttribArray(1);
    glVertexAttribPointer(1, 3, GL_FLOAT, GL_FALSE, 6 * sizeof(float), (void*)(3 * sizeof(float)));
}

void drawMesh(GLuint vao, GLuint count, const Mat4& vp, const Mat4& model, Color3 col, float unlit = 0.0f) {
    Mat4 mvp = Mat4::mul(vp, model);
    glUniformMatrix4fv(g.locMvp, 1, GL_FALSE, mvp.m);
    glUniformMatrix4fv(g.locModel, 1, GL_FALSE, model.m);
    glUniform3f(g.locColor, col.r, col.g, col.b);
    glUniform1f(g.locUnlit, unlit);
    glBindVertexArray(vao);
    glDrawArrays(GL_TRIANGLES, 0, count);
}

void drawBird(const Mat4& vp, const Mat4& root, int speciesId, int hatId, int scarfId, int glassesId, float flapPhase, float windAmp) {
    const BirdSpec& sp = kBirds[std::clamp(speciesId, 0, 5)];

    // Torso & belly
    drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(root, Mat4::scale(1.05f, 0.72f, 2.55f * sp.bodyLen)), sp.body);
    drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(root, Mat4::mul(Mat4::translate(0, -0.22f, 0.25f), Mat4::scale(0.86f, 0.42f, 1.85f * sp.bodyLen))), sp.belly);

    // Head + beak + eyes
    Mat4 headM = Mat4::mul(root, Mat4::translate(0, 0.28f, 1.48f * sp.bodyLen));
    drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(headM, Mat4::scale(0.76f * sp.headScale, 0.68f * sp.headScale, 0.82f * sp.headScale)), sp.head);
    drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(headM, Mat4::mul(Mat4::translate(0, -0.04f, 0.56f * sp.headScale), Mat4::scale(0.24f, 0.20f, 0.48f))), sp.beak);
    Color3 eyeCol{0.05f, 0.05f, 0.06f};
    drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(headM, Mat4::mul(Mat4::translate( 0.34f * sp.headScale, 0.08f, 0.20f * sp.headScale), Mat4::scale(0.12f, 0.12f, 0.12f))), eyeCol);
    drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(headM, Mat4::mul(Mat4::translate(-0.34f * sp.headScale, 0.08f, 0.20f * sp.headScale), Mat4::scale(0.12f, 0.12f, 0.12f))), eyeCol);

    // Tail fan
    Mat4 tailM = Mat4::mul(root, Mat4::translate(0, 0.06f, -1.65f * sp.bodyLen));
    drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(tailM, Mat4::scale(1.18f, 0.10f, 1.15f * sp.tailLen)), sp.wingTip);

    // Articulated left & right flapping wings (inner + outer tip)
    float flap = std::sin(flapPhase) * 0.46f;
    for (int side : {1, -1}) {
        Mat4 sh = Mat4::mul(root, Mat4::mul(Mat4::translate(0.48f * side, 0.14f, 0.12f), Mat4::rotZ(flap * side)));
        drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(sh, Mat4::mul(Mat4::translate(1.35f * sp.wingSpan * side, 0, 0), Mat4::scale(2.7f * sp.wingSpan, 0.12f, 1.08f * sp.wingChord))), sp.body);
        Mat4 wr = Mat4::mul(sh, Mat4::mul(Mat4::translate(2.65f * sp.wingSpan * side, 0, -0.10f), Mat4::rotZ(flap * 0.48f * side)));
        drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(wr, Mat4::mul(Mat4::translate(0.85f * sp.wingSpan * side, 0, -0.12f), Mat4::scale(1.75f * sp.wingSpan, 0.08f, 0.72f * sp.wingChord))), sp.wingTip);
    }

    // ---- EQUIPPED ACCESSORIES (real-time in BOTH Customization 360° & Race!) ----
    if (hatId >= 1 && hatId <= 10) {
        Color3 hc = kHatColors[hatId];
        Mat4 hBase = Mat4::mul(headM, Mat4::translate(0, 0.42f * sp.headScale, 0.0f));
        if (hatId == 5) {
            // Royal Crown
            drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(hBase, Mat4::scale(0.68f, 0.24f, 0.68f)), hc, 0.15f);
            for (int p = -1; p <= 1; ++p) {
                drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(hBase, Mat4::mul(Mat4::translate(p * 0.24f, 0.20f, 0.24f), Mat4::scale(0.14f, 0.24f, 0.14f))), hc, 0.2f);
            }
        } else if (hatId == 3) {
            // Top Hat
            drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(hBase, Mat4::scale(0.92f, 0.08f, 0.92f)), hc);
            drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(hBase, Mat4::mul(Mat4::translate(0, 0.28f, 0), Mat4::scale(0.58f, 0.50f, 0.58f))), hc);
        } else if (hatId == 2) {
            // Desert Keffiyeh / Headwrap
            drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(hBase, Mat4::scale(0.84f, 0.20f, 0.84f)), hc);
            drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(hBase, Mat4::mul(Mat4::translate(0, 0.12f, 0), Mat4::scale(0.76f, 0.10f, 0.76f))), {0.1f, 0.1f, 0.12f});
        } else if (hatId == 4 || hatId == 6 || hatId == 9) {
            // Brimmed Caps / Cowboy / Sun Hat
            drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(hBase, Mat4::scale(0.76f, 0.26f, 0.78f)), hc);
            drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(hBase, Mat4::mul(Mat4::translate(0, -0.08f, hatId == 4 ? 0.36f : 0.0f), Mat4::scale(hatId == 4 ? 0.72f : 1.18f, 0.07f, hatId == 4 ? 0.52f : 1.18f))), hc);
        } else {
            // Pilot / Aviator / Beanie / Viking
            drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(hBase, Mat4::scale(0.78f, 0.30f, 0.82f)), hc);
            if (hatId == 8) {
                Color3 horn{0.92f, 0.90f, 0.82f};
                drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(hBase, Mat4::mul(Mat4::translate( 0.46f, 0.16f, 0), Mat4::rotZ(-0.5f))), horn);
                drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(hBase, Mat4::mul(Mat4::translate(-0.46f, 0.16f, 0), Mat4::rotZ( 0.5f))), horn);
            }
        }
    }

    if (glassesId >= 1 && glassesId <= 10) {
        Color3 gc = kGlassColors[glassesId];
        Mat4 gBase = Mat4::mul(headM, Mat4::translate(0, 0.08f, 0.36f * sp.headScale));
        float lensW = (glassesId == 2 || glassesId == 4) ? 0.84f : 0.30f;
        if (glassesId == 2 || glassesId == 4) {
            drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(gBase, Mat4::scale(lensW, 0.22f, 0.12f)), gc, glassesId == 2 ? 0.5f : 0.1f);
        } else {
            drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(gBase, Mat4::mul(Mat4::translate( 0.24f, 0, 0), Mat4::scale(lensW, 0.22f, 0.10f))), gc, 0.15f);
            drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(gBase, Mat4::mul(Mat4::translate(-0.24f, 0, 0), Mat4::scale(lensW, 0.22f, 0.10f))), gc, 0.15f);
            drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(gBase, Mat4::scale(0.22f, 0.06f, 0.08f)), {0.82f, 0.78f, 0.70f});
        }
    }

    if (scarfId >= 1 && scarfId <= 5) {
        Color3 sc = kScarfColors[scarfId];
        // Neck collar
        drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(root, Mat4::mul(Mat4::translate(0, 0.16f, 0.96f * sp.bodyLen), Mat4::scale(0.88f, 0.24f, 0.42f))), sc);
        // 6 animated wind-flowing scarf tail segments
        for (int i = 0; i < 6; ++i) {
            float t = (float)(i + 1);
            float waveX = std::sin(g.timeSec * (5.5f + windAmp * 5.0f) - t * 0.85f) * (0.10f + t * 0.055f);
            float waveY = std::cos(g.timeSec * (4.2f + windAmp * 3.0f) - t * 0.65f) * (0.04f + t * 0.025f);
            Mat4 seg = Mat4::mul(root, Mat4::mul(Mat4::translate(waveX, 0.18f + waveY, 0.72f * sp.bodyLen - t * 0.42f), Mat4::scale(0.32f - t * 0.02f, 0.07f, 0.44f)));
            drawMesh(g.cubeVao, g.cubeCount, vp, seg, sc, 0.05f);
        }
    }
}

void buildCourse() {
    g.gates.clear();
    g.powerUps.clear();
    g.buildings.clear();
    g.buildingScales.clear();

    float seed = (float)(g.cityId * 13 + g.stageId * 7 + 1);
    for (int i = 0; i < kTotalGates; ++i) {
        float theta = (i / (float)kTotalGates) * 2.0f * kPi;
        float rad = 210.0f + std::sin(theta * 3.0f + seed) * 58.0f;
        float gx = std::cos(theta) * rad;
        float gz = std::sin(theta) * rad;
        float gy = 42.0f + std::sin(theta * 2.0f + g.stageId) * 14.0f;
        float nextT = ((i + 1) / (float)kTotalGates) * 2.0f * kPi;
        float nextR = 210.0f + std::sin(nextT * 3.0f + seed) * 58.0f;
        float yaw = std::atan2(std::cos(nextT) * nextR - gx, std::sin(nextT) * nextR - gz);
        g.gates.push_back({{gx, gy, gz}, yaw});

        if (i % 3 == 1) {
            g.powerUps.push_back({{gx + std::cos(theta + 0.2f) * 16.0f, gy + 2.0f, gz + std::sin(theta + 0.2f) * 16.0f}, (i / 3) % 4, true, 0.0f});
        }
    }

    // Build stylized city skyline blocks around the landmark center
    int count = 48 + g.qualityTier * 14;
    for (int i = 0; i < count; ++i) {
        float ang = i * 2.39996f + seed * 0.1f;
        float dist = 42.0f + std::fmod(i * 19.7f, 250.0f);
        float bx = std::cos(ang) * dist;
        float bz = std::sin(ang) * dist;
        if (dist < 48.0f) continue;
        float w = 14.0f + std::fmod(i * 5.3f, 18.0f);
        float d = 14.0f + std::fmod(i * 7.1f, 18.0f);
        float h = 16.0f + std::fmod(i * 11.3f, 44.0f);
        g.buildings.push_back({bx, h * 0.5f, bz});
        g.buildingScales.push_back({w, h, d});
    }
}

void resetRace() {
    buildCourse();
    g.gateIdx = 0;
    g.coinsCollected = 0;
    g.raceTime = 0.0f;
    g.finished = false;
    g.fuel = 100.0f;
    g.turboLocked = false;
    g.rollTimer = g.rollBoost = g.rollCooldown = 0.0f;
    g.shieldTimer = g.boostTimer = g.magnetTimer = 0.0f;
    g.energyBonus = 0.0f;
    g.hitFlash = g.borderWarn = 0.0f;
    g.steerXSmooth = g.steerYSmooth = 0.0f;
    g.speed = 32.0f;

    const Gate& g0 = g.gates[0];
    g.pos = {g0.pos.x - std::sin(g0.yaw) * 42.0f, g0.pos.y, g0.pos.z - std::cos(g0.yaw) * 42.0f};
    g.prevPos = g.pos;
    g.yaw = g0.yaw;
    g.pitch = 0.0f;
    g.bank = 0.0f;

    g.ai.clear();
    int n = std::clamp(g.cpuCount, 0, kMaxAI);
    float diffBase = 24.0f + g.difficulty * 4.8f; // Easy=24, Med=28.8, Hard=33.6, Legend=38.4
    static const Color3 aiTints[10] = {
        {0.82f,0.22f,0.22f},{0.20f,0.42f,0.88f},{0.18f,0.72f,0.42f},{0.82f,0.48f,0.16f},{0.64f,0.24f,0.84f},
        {0.14f,0.76f,0.78f},{0.88f,0.78f,0.20f},{0.88f,0.30f,0.58f},{0.48f,0.82f,0.22f},{0.94f,0.94f,0.96f}
    };
    for (int i = 0; i < n; ++i) {
        float side = (i - (n - 1) * 0.5f) * 6.5f;
        AIRacer r{};
        r.pos = {
            g.pos.x + std::cos(g0.yaw) * side - std::sin(g0.yaw) * (4.0f + (i % 3) * 5.0f),
            g.pos.y + (i % 2) * 3.0f,
            g.pos.z - std::sin(g0.yaw) * side - std::cos(g0.yaw) * (4.0f + (i % 3) * 5.0f)
        };
        r.yaw = g0.yaw;
        r.baseSpeed = diffBase + (i % 4) * 1.4f;
        r.weavePhase = i * 1.3f;
        r.mistakeTimer = 3.0f + (i % 5) * 1.7f;
        r.gateIdx = 0;
        r.birdId = i % 6;
        r.tint = aiTints[i];
        g.ai.push_back(r);
    }
    g.rank = 1;
}

void drawCityLandmark(const Mat4& vp, const CityPalette& cp) {
    // Ground plane
    drawMesh(g.discVao, g.discCount, vp, Mat4::mul(Mat4::translate(0, 0, 0), Mat4::scale(420, 1, 420)), cp.ground);

    // Distinct landmark centerpiece per city + stage
    Color3 accent = cp.accent;
    if (g.cityId == 2) {
        // Giza: Pyramid stepped silhouette
        for (int s = 0; s < 5; ++s) {
            float sz = 62.0f - s * 11.5f;
            drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(Mat4::translate(0, s * 12.0f + 6.0f, 0), Mat4::scale(sz, 12.0f, sz)), {0.84f, 0.72f, 0.48f});
        }
    } else if (g.cityId == 6 && g.stageId == 0) {
        // Rome Colosseum ring
        drawMesh(g.ringVao, g.ringCount, vp, Mat4::mul(Mat4::translate(0, 18, 0), Mat4::mul(Mat4::rotX(kPi * 0.5f), Mat4::scale(48, 48, 36))), {0.82f, 0.74f, 0.60f});
    } else if (g.cityId == 9) {
        // San Francisco Golden Gate Towers
        drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(Mat4::translate(-28, 48, 0), Mat4::scale(8, 96, 8)), accent);
        drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(Mat4::translate( 28, 48, 0), Mat4::scale(8, 96, 8)), accent);
        drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(Mat4::translate(0, 22, 0), Mat4::scale(120, 4, 14)), accent);
    } else {
        // Spire / Cathedral / Tower silhouette tailored to city palette
        float h = 76.0f + g.stageId * 18.0f;
        drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(Mat4::translate(0, h * 0.5f, 0), Mat4::scale(18, h, 18)), accent);
        drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(Mat4::translate(0, h + 14.0f, 0), Mat4::scale(6, 28, 6)), {0.92f, 0.94f, 0.98f}, 0.25f);
    }

    // Surrounding buildings
    for (size_t i = 0; i < g.buildings.size(); ++i) {
        float tone = 0.72f + (i % 4) * 0.06f;
        Color3 bc{cp.ground.r * tone, cp.ground.g * tone, cp.ground.b * tone};
        drawMesh(g.cubeVao, g.cubeCount, vp, Mat4::mul(Mat4::translate(g.buildings[i].x, g.buildings[i].y, g.buildings[i].z), Mat4::scale(g.buildingScales[i].x, g.buildingScales[i].y, g.buildingScales[i].z)), bc);
    }
}

void initGL() {
    static const char* kVS = R"(#version 300 es
        layout(location=0) in vec3 aPos;
        layout(location=1) in vec3 aNorm;
        uniform mat4 uMvp;
        uniform mat4 uModel;
        out vec3 vNorm;
        out float vDist;
        void main() {
            vec4 w = uModel * vec4(aPos, 1.0);
            gl_Position = uMvp * vec4(aPos, 1.0);
            vNorm = mat3(uModel) * aNorm;
            vDist = length(w.xyz);
        }
    )";
    static const char* kFS = R"(#version 300 es
        precision mediump float;
        in vec3 vNorm;
        in float vDist;
        uniform vec3 uColor;
        uniform vec3 uFogColor;
        uniform vec3 uSunDir;
        uniform float uUnlit;
        out vec4 fragColor;
        vec3 aces(vec3 x) {
            return clamp((x*(2.51*x+0.03))/(x*(2.43*x+0.59)+0.14), 0.0, 1.0);
        }
        void main() {
            vec3 n = normalize(vNorm);
            float ndl = max(dot(n, normalize(uSunDir)), 0.0);
            float hemi = 0.42 + 0.25 * n.y;
            vec3 lit = uColor * (hemi + ndl * 0.85);
            vec3 col = mix(lit, uColor, uUnlit);
            float fog = clamp((vDist - 120.0) / 420.0, 0.0, 0.72);
            col = mix(col, uFogColor, fog * (1.0 - uUnlit * 0.7));
            col = pow(aces(col), vec3(1.0 / 2.2));
            fragColor = vec4(col, 1.0);
        }
    )";
    GLuint vs = compileShader(GL_VERTEX_SHADER, kVS);
    GLuint fs = compileShader(GL_FRAGMENT_SHADER, kFS);
    g.prog = glCreateProgram();
    glAttachShader(g.prog, vs);
    glAttachShader(g.prog, fs);
    glLinkProgram(g.prog);
    glDeleteShader(vs);
    glDeleteShader(fs);

    g.locMvp = glGetUniformLocation(g.prog, "uMvp");
    g.locModel = glGetUniformLocation(g.prog, "uModel");
    g.locColor = glGetUniformLocation(g.prog, "uColor");
    g.locFogColor = glGetUniformLocation(g.prog, "uFogColor");
    g.locSunDir = glGetUniformLocation(g.prog, "uSunDir");
    g.locUnlit = glGetUniformLocation(g.prog, "uUnlit");

    buildUnitCube();
    buildRing();
    buildDisc();
    buildCourse();
    glEnable(GL_DEPTH_TEST);
    g.glReady = true;
    LOGI("GLES3 Engine Ready: %s", glGetString(GL_VERSION));
}

void updateSimulation(float dt) {
    g.timeSec += dt;
    if (g.mode == 1) {
        g.customSpin += (0.55f + g.customSpinVel) * dt;
        g.customSpinVel *= std::pow(0.08f, dt);
        return;
    }
    if (g.mode != 2 || g.finished) return;

    g.raceTime += dt;
    g.steerXSmooth += (g.steerX - g.steerXSmooth) * std::min(1.0f, dt * 8.5f);
    g.steerYSmooth += (g.steerY - g.steerYSmooth) * std::min(1.0f, dt * 7.5f);

    float sy = g.steerYSmooth;
    if (g.pos.y < 10.0f && sy > 0.0f) sy *= std::max(0.0f, (g.pos.y - 5.0f) / 5.0f);

    g.yaw -= g.steerXSmooth * 2.05f * dt;
    float tgtPitch = -sy * 0.52f;
    g.pitch += (tgtPitch - g.pitch) * std::min(1.0f, dt * 6.5f);

    if (g.fuel <= 2.0f) g.turboLocked = true;
    if (g.turboLocked && g.fuel >= 22.0f) g.turboLocked = false;
    bool turboOn = g.turboHeld && !g.turboLocked && g.fuel > 2.0f;
    g.fuel = turboOn ? std::max(0.0f, g.fuel - dt * 26.0f) : std::min(100.0f, g.fuel + dt * 13.0f);

    g.rollCooldown = std::max(0.0f, g.rollCooldown - dt);
    g.rollBoost = std::max(0.0f, g.rollBoost - dt);
    g.shieldTimer = std::max(0.0f, g.shieldTimer - dt);
    g.boostTimer = std::max(0.0f, g.boostTimer - dt);
    g.magnetTimer = std::max(0.0f, g.magnetTimer - dt);
    g.hitFlash = std::max(0.0f, g.hitFlash - dt * 2.5f);
    if (g.rollTimer > 0.0f) {
        g.rollTimer = std::max(0.0f, g.rollTimer - dt);
        g.bank -= dt * (2.0f * kPi / 0.55f);
    } else {
        g.bank += (-g.steerXSmooth * 0.48f - g.bank) * std::min(1.0f, dt * 8.0f);
    }

    bool diving = g.pitch < -0.22f;
    g.energyBonus = diving ? std::min(14.0f, g.energyBonus + dt * 11.0f) : std::max(0.0f, g.energyBonus - dt * 4.5f);
    float tgtSpeed = 30.0f + g.energyBonus;
    if (g.brakeHeld) tgtSpeed = 14.0f;
    if (turboOn) tgtSpeed = std::max(tgtSpeed, 56.0f);
    if (g.rollBoost > 0.0f) tgtSpeed *= 1.28f;
    if (g.boostTimer > 0.0f) tgtSpeed *= 1.22f;
    g.speed += (tgtSpeed - g.speed) * std::min(1.0f, dt * 4.8f);

    g.prevPos = g.pos;
    float cp = std::cos(g.pitch);
    g.pos.x += std::sin(g.yaw) * cp * g.speed * dt;
    g.pos.y += std::sin(g.pitch) * g.speed * dt;
    g.pos.z += std::cos(g.yaw) * cp * g.speed * dt;

    // Soft invisible arena border keeps player cleanly inside city!
    float rDist = std::hypot(g.pos.x, g.pos.z);
    if (rDist > kArenaRadius - 35.0f) {
        g.borderWarn = std::min(1.0f, (rDist - (kArenaRadius - 35.0f)) / 35.0f);
        float backYaw = std::atan2(-g.pos.x, -g.pos.z);
        float dYaw = backYaw - g.yaw;
        while (dYaw > kPi) dYaw -= 2.0f * kPi;
        while (dYaw < -kPi) dYaw += 2.0f * kPi;
        g.yaw += dYaw * std::min(1.0f, dt * 2.2f);
        if (rDist > kArenaRadius) {
            float s = kArenaRadius / rDist;
            g.pos.x *= s; g.pos.z *= s;
        }
    } else {
        g.borderWarn = 0.0f;
    }
    g.pos.y = std::clamp(g.pos.y, 5.5f, 165.0f);

    // REAL accurate world-space speedometer (delta position / delta time * 3.6)
    float realDist = len3(g.pos - g.prevPos);
    float rawKmh = (dt > 1e-4f) ? (realDist / dt) * 3.6f : 0.0f;
    g.measuredSpeedKmh += (rawKmh - g.measuredSpeedKmh) * std::min(1.0f, dt * 10.0f);

    // Active gate check
    float playerScore = g.gateIdx * 10000.0f;
    if (g.gateIdx < (int)g.gates.size()) {
        float dg = len3(g.gates[g.gateIdx].pos - g.pos);
        playerScore = g.gateIdx * 10000.0f - dg;
        if (dg < 24.0f) {
            g.gateIdx++;
            g.coinsCollected += 1;
            g.fuel = std::min(100.0f, g.fuel + 18.0f);
            g.boostTimer = 0.65f;
            if (g.gateIdx >= kTotalGates) g.finished = true;
        }
    }

    // Power-ups collection
    float pickupR = g.magnetTimer > 0.0f ? 28.0f : 12.0f;
    for (auto& p : g.powerUps) {
        if (!p.active) { p.respawn -= dt; if (p.respawn <= 0.0f) p.active = true; continue; }
        if (len3(p.pos - g.pos) < pickupR) {
            p.active = false; p.respawn = 12.0f;
            if (p.type == 0) g.fuel = 100.0f;
            else if (p.type == 1) g.boostTimer = 2.6f;
            else if (p.type == 2) g.shieldTimer = 5.0f;
            else { g.magnetTimer = 6.0f; g.coinsCollected += 2; }
        }
    }

    // Advanced AI with realistic mistakes, weave, and soft arena borders
    int ahead = 0;
    for (auto& r : g.ai) {
        const Gate& ag = g.gates[r.gateIdx % kTotalGates];
        r.mistakeTimer -= dt;
        if (r.mistakeTimer <= 0.0f) {
            // Higher difficulty = fewer/smaller mistakes, Easy = frequent wide turns
            float mag = 16.0f - g.difficulty * 3.2f;
            r.mistakeOffset = std::sin(g.timeSec * 3.7f + r.weavePhase) * std::max(2.0f, mag);
            r.mistakeTimer = 2.5f + g.difficulty * 1.4f;
        }
        float wx = ag.pos.x + r.mistakeOffset + std::sin(g.timeSec * 1.3f + r.weavePhase) * 5.0f;
        float wy = ag.pos.y + std::cos(g.timeSec * 1.1f + r.weavePhase) * 3.0f;
        Vec3 to = Vec3{wx, wy, ag.pos.z} - r.pos;
        float d = std::max(0.1f, len3(to));
        float spd = r.baseSpeed * (r.mistakeOffset != 0.0f ? 0.94f : 1.0f);
        r.pos = r.pos + to * (spd * dt / d);

        float ar = std::hypot(r.pos.x, r.pos.z);
        if (ar > kArenaRadius) {
            r.pos.x *= (kArenaRadius / ar);
            r.pos.z *= (kArenaRadius / ar);
        }
        r.yaw = std::atan2(to.x, to.z);
        float dExact = len3(ag.pos - r.pos);
        if (dExact < 22.0f) r.gateIdx++;
        if (r.gateIdx * 10000.0f - dExact > playerScore) ahead++;
    }
    g.rank = ahead + 1;
}

void renderFrame() {
    if (!g.glReady) return;
    const CityPalette& cp = kCities[std::clamp(g.cityId, 0, 9)];
    glViewport(0, 0, g.width, g.height);
    glClearColor(cp.skyHor.r * 0.85f, cp.skyHor.g * 0.88f, cp.skyHor.b * 0.95f, 1.0f);
    glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
    glUseProgram(g.prog);
    glUniform3f(g.locFogColor, cp.skyHor.r, cp.skyHor.g, cp.skyHor.b);
    glUniform3f(g.locSunDir, 0.55f, 0.72f, 0.42f);

    float aspect = g.width / (float)std::max(1, g.height);

    if (g.mode == 1) {
        // CUSTOMIZATION 360° TURNTABLE (ONLY in Customization Menu!)
        Mat4 proj = Mat4::perspective(0.72f, aspect, 0.2f, 120.0f);
        Mat4 view = Mat4::lookAt({0.0f, 2.35f, 8.2f}, {0.0f, 0.75f, 0.0f}, {0, 1, 0});
        Mat4 vp = Mat4::mul(proj, view);

        // Glowing metallic platform + trim ring
        drawMesh(g.discVao, g.discCount, vp, Mat4::mul(Mat4::translate(0, -1.15f, 0), Mat4::scale(3.6f, 1, 3.6f)), {0.14f, 0.17f, 0.24f});
        drawMesh(g.ringVao, g.ringCount, vp, Mat4::mul(Mat4::translate(0, -1.10f, 0), Mat4::mul(Mat4::rotX(kPi * 0.5f), Mat4::scale(3.55f, 3.55f, 1.2f))), {0.94f, 0.74f, 0.22f}, 0.65f);

        Mat4 root = Mat4::mul(Mat4::translate(0, 0.55f + std::sin(g.timeSec * 2.2f) * 0.12f, 0), Mat4::rotY(g.customSpin));
        drawBird(vp, root, g.birdId, g.hatId, g.scarfId, g.glassesId, g.timeSec * 3.8f, 0.6f);
        return;
    }

    if (g.mode == 0) {
        // Calm scenic menu background (no turntable!)
        float t = g.timeSec * 0.14f;
        Vec3 eye{std::cos(t) * 145.0f, 68.0f, std::sin(t) * 145.0f};
        Mat4 proj = Mat4::perspective(0.95f, aspect, 0.5f, 950.0f);
        Mat4 view = Mat4::lookAt(eye, {0, 32, 0}, {0, 1, 0});
        Mat4 vp = Mat4::mul(proj, view);
        drawCityLandmark(vp, cp);
        return;
    }

    // RACE MODE
    float camYaw = g.yaw + g.camYawOffset;
    float fov = g.turboHeld && !g.turboLocked ? 1.22f : 1.02f;
    Vec3 eye{
        g.pos.x - std::sin(camYaw) * 15.0f,
        g.pos.y + 5.2f + g.camPitchOffset * 6.0f,
        g.pos.z - std::cos(camYaw) * 15.0f
    };
    Vec3 look{
        g.pos.x + std::sin(g.yaw) * 18.0f,
        g.pos.y + 1.4f + std::sin(g.pitch) * 10.0f,
        g.pos.z + std::cos(g.yaw) * 18.0f
    };
    Mat4 proj = Mat4::perspective(fov, aspect, 0.5f, 1000.0f);
    Mat4 view = Mat4::lookAt(eye, look, {0, 1, 0});
    Mat4 vp = Mat4::mul(proj, view);

    drawCityLandmark(vp, cp);

    // Draw gates
    for (size_t i = 0; i < g.gates.size(); ++i) {
        const Gate& gt = g.gates[i];
        bool active = ((int)i == g.gateIdx);
        Color3 gc = active ? Color3{0.98f, 0.76f, 0.14f} : Color3{0.22f, 0.74f, 0.96f};
        Mat4 gm = Mat4::mul(Mat4::translate(gt.pos.x, gt.pos.y, gt.pos.z), Mat4::mul(Mat4::rotY(gt.yaw), Mat4::scale(16.0f, 16.0f, 16.0f)));
        drawMesh(g.ringVao, g.ringCount, vp, gm, gc, active ? 0.65f : 0.30f);
    }

    // Draw power-ups
    for (const auto& p : g.powerUps) {
        if (!p.active) continue;
        Color3 pc = p.type == 0 ? Color3{0.98f, 0.45f, 0.12f} : (p.type == 1 ? Color3{0.18f, 0.90f, 0.52f} : (p.type == 2 ? Color3{0.22f, 0.76f, 0.98f} : Color3{0.96f, 0.80f, 0.16f}));
        Mat4 pm = Mat4::mul(Mat4::translate(p.pos.x, p.pos.y + std::sin(g.timeSec * 3.0f) * 1.2f, p.pos.z), Mat4::mul(Mat4::rotY(g.timeSec * 2.2f), Mat4::scale(3.4f, 3.4f, 3.4f)));
        drawMesh(g.cubeVao, g.cubeCount, vp, pm, pc, 0.65f);
    }

    // Player bird with equipped cosmetics
    Mat4 playerM = Mat4::mul(Mat4::translate(g.pos.x, g.pos.y, g.pos.z), Mat4::mul(Mat4::rotY(g.yaw), Mat4::mul(Mat4::rotX(-g.pitch), Mat4::rotZ(g.bank))));
    drawBird(vp, playerM, g.birdId, g.hatId, g.scarfId, g.glassesId, g.timeSec * (g.turboHeld ? 14.0f : 7.5f), g.turboHeld ? 1.0f : 0.45f);

    // AI opponents
    for (const auto& r : g.ai) {
        Mat4 am = Mat4::mul(Mat4::translate(r.pos.x, r.pos.y, r.pos.z), Mat4::rotY(r.yaw));
        drawBird(vp, am, r.birdId, 0, 0, 0, g.timeSec * 7.0f + r.weavePhase, 0.3f);
    }

    // Live Multiplayer Remote Players (synced via Firebase Firestore rooms)
    for (const auto& rp : g.remotes) {
        Mat4 rm = Mat4::mul(Mat4::translate(rp.pos.x, rp.pos.y, rp.pos.z), Mat4::rotY(rp.yaw));
        drawBird(vp, rm, rp.birdId, 0, 3, 0, g.timeSec * 8.2f, 0.7f);
        drawMesh(g.ringVao, g.ringCount, vp, Mat4::mul(Mat4::translate(rp.pos.x, rp.pos.y + 2.8f, rp.pos.z), Mat4::mul(Mat4::rotX(kPi * 0.5f), Mat4::scale(1.6f, 1.6f, 1.6f))), {0.22f, 0.74f, 0.97f}, 0.85f);
    }
}

} // namespace

extern "C" {

JNIEXPORT void JNICALL Java_com_raceoftheworlds_game_GameNative_initGL(JNIEnv*, jclass) {
    initGL();
}

JNIEXPORT void JNICALL Java_com_raceoftheworlds_game_GameNative_resize(JNIEnv*, jclass, jint w, jint h) {
    g.width = std::max(1, (int)w);
    g.height = std::max(1, (int)h);
}

JNIEXPORT void JNICALL Java_com_raceoftheworlds_game_GameNative_step(JNIEnv*, jclass, jfloat dt) {
    float safeDt = std::clamp((float)dt, 0.001f, 0.05f);
    updateSimulation(safeDt);
    renderFrame();
}

JNIEXPORT void JNICALL Java_com_raceoftheworlds_game_GameNative_setMode(JNIEnv*, jclass, jint mode) {
    g.mode = (int)mode;
    if (g.mode == 2) resetRace();
}

JNIEXPORT void JNICALL Java_com_raceoftheworlds_game_GameNative_configureRace(JNIEnv*, jclass, jint cityId, jint stageId, jint difficulty, jint cpuCount) {
    g.cityId = std::clamp((int)cityId, 0, 9);
    g.stageId = std::clamp((int)stageId, 0, 2);
    g.difficulty = std::clamp((int)difficulty, 0, 3);
    g.cpuCount = std::clamp((int)cpuCount, 0, kMaxAI);
    buildCourse();
}

JNIEXPORT void JNICALL Java_com_raceoftheworlds_game_GameNative_setLoadout(JNIEnv*, jclass, jint birdId, jint hatId, jint scarfId, jint glassesId) {
    g.birdId = std::clamp((int)birdId, 0, 5);
    g.hatId = std::clamp((int)hatId, 0, 10);
    g.scarfId = std::clamp((int)scarfId, 0, 5);
    g.glassesId = std::clamp((int)glassesId, 0, 10);
}

JNIEXPORT void JNICALL Java_com_raceoftheworlds_game_GameNative_setQuality(JNIEnv*, jclass, jint tier) {
    g.qualityTier = std::clamp((int)tier, 0, 3);
}

JNIEXPORT void JNICALL Java_com_raceoftheworlds_game_GameNative_setInput(JNIEnv*, jclass, jfloat sx, jfloat sy, jboolean turbo, jboolean brake) {
    g.steerX = std::clamp((float)sx, -1.0f, 1.0f);
    g.steerY = std::clamp((float)sy, -1.0f, 1.0f);
    g.turboHeld = (turbo == JNI_TRUE);
    g.brakeHeld = (brake == JNI_TRUE);
}

JNIEXPORT void JNICALL Java_com_raceoftheworlds_game_GameNative_setCameraOffset(JNIEnv*, jclass, jfloat yawOff, jfloat pitchOff) {
    g.camYawOffset = std::clamp((float)yawOff, -1.8f, 1.8f);
    g.camPitchOffset = std::clamp((float)pitchOff, -1.0f, 1.0f);
}

JNIEXPORT void JNICALL Java_com_raceoftheworlds_game_GameNative_spinShowcase(JNIEnv*, jclass, jfloat delta) {
    g.customSpin += (float)delta;
    g.customSpinVel = std::clamp((float)delta * 4.5f, -4.0f, 4.0f);
}

JNIEXPORT void JNICALL Java_com_raceoftheworlds_game_GameNative_triggerRoll(JNIEnv*, jclass) {
    if (g.rollCooldown <= 0.0f && g.rollTimer <= 0.0f) {
        g.rollTimer = 0.55f;
        g.rollBoost = 1.15f;
        g.rollCooldown = 2.5f;
    }
}

JNIEXPORT jfloatArray JNICALL Java_com_raceoftheworlds_game_GameNative_getTelemetry(JNIEnv* env, jclass) {
    // [0]=speedKmh, [1]=alt, [2]=fuel, [3]=rank, [4]=gateIdx+1, [5]=raceTime, [6]=coins, [7]=finished, [8]=borderWarn, [9]=playerX, [10]=playerZ, [11]=playerYaw
    float data[12] = {
        g.measuredSpeedKmh, g.pos.y, g.fuel, (float)g.rank,
        (float)std::min(kTotalGates, g.gateIdx + 1), g.raceTime,
        (float)g.coinsCollected, g.finished ? 1.0f : 0.0f,
        g.borderWarn, g.pos.x, g.pos.z, g.yaw
    };
    jfloatArray out = env->NewFloatArray(12);
    env->SetFloatArrayRegion(out, 0, 12, data);
    return out;
}

JNIEXPORT jfloatArray JNICALL Java_com_raceoftheworlds_game_GameNative_getMinimapPositions(JNIEnv* env, jclass) {
    // Returns [count, x0, z0, yaw0, ...] for all active AI CPUs
    int n = (int)g.ai.size();
    std::vector<float> out(1 + n * 3, 0.0f);
    out[0] = (float)n;
    for (int i = 0; i < n; ++i) {
        out[1 + i * 3 + 0] = g.ai[i].pos.x;
        out[1 + i * 3 + 1] = g.ai[i].pos.z;
        out[1 + i * 3 + 2] = g.ai[i].yaw;
    }
    jfloatArray arr = env->NewFloatArray((jsize)out.size());
    env->SetFloatArrayRegion(arr, 0, (jsize)out.size(), out.data());
    return arr;
}

JNIEXPORT void JNICALL Java_com_raceoftheworlds_game_GameNative_setRemotePlayers(JNIEnv* env, jclass, jfloatArray data) {
    if (!data) { g.remotes.clear(); return; }
    jsize len = env->GetArrayLength(data);
    int n = len / 5;
    std::vector<float> buf(len);
    env->GetFloatArrayRegion(data, 0, len, buf.data());
    g.remotes.clear();
    g.remotes.reserve(n);
    for (int i = 0; i < n; ++i) {
        g.remotes.push_back({{buf[i * 5 + 0], buf[i * 5 + 1], buf[i * 5 + 2]}, buf[i * 5 + 3], (int)buf[i * 5 + 4]});
    }
}

} // extern "C"
