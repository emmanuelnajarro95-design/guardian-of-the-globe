#include <SDL.h>
#include <SDL_main.h>

#include <algorithm>
#include <array>
#include <cctype>
#include <string>

namespace {

using Glyph = std::array<unsigned char, 5>;

// Compact original 3x5 bitmap alphabet used only by this Android smoke-test screen.
Glyph glyph(char c) {
    switch (c) {
    case 'A': return {2,5,7,5,5}; case 'B': return {6,5,6,5,6};
    case 'C': return {3,4,4,4,3}; case 'D': return {6,5,5,5,6};
    case 'E': return {7,4,6,4,7}; case 'F': return {7,4,6,4,4};
    case 'G': return {3,4,5,5,3}; case 'H': return {5,5,7,5,5};
    case 'I': return {7,2,2,2,7}; case 'J': return {1,1,1,5,2};
    case 'K': return {5,5,6,5,5}; case 'L': return {4,4,4,4,7};
    case 'M': return {5,7,7,5,5}; case 'N': return {5,7,7,7,5};
    case 'O': return {2,5,5,5,2}; case 'P': return {6,5,6,4,4};
    case 'Q': return {2,5,5,3,1}; case 'R': return {6,5,6,5,5};
    case 'S': return {3,4,2,1,6}; case 'T': return {7,2,2,2,2};
    case 'U': return {5,5,5,5,7}; case 'V': return {5,5,5,5,2};
    case 'W': return {5,5,7,7,5}; case 'X': return {5,5,2,5,5};
    case 'Y': return {5,5,2,2,2}; case 'Z': return {7,1,2,4,7};
    case '0': return {7,5,5,5,7}; case '1': return {2,6,2,2,7};
    case '2': return {6,1,2,4,7}; case '3': return {6,1,2,1,6};
    case '4': return {5,5,7,1,1}; case '5': return {7,4,6,1,6};
    case '6': return {3,4,7,5,7}; case '7': return {7,1,2,2,2};
    case '8': return {7,5,7,5,7}; case '9': return {7,5,7,1,6};
    case ':': return {0,2,0,2,0}; case '.': return {0,0,0,0,2};
    case '-': return {0,0,7,0,0}; case '/': return {1,1,2,4,4};
    default: return {0,0,0,0,0};
    }
}

void setColor(SDL_Renderer *r, Uint8 red, Uint8 green, Uint8 blue, Uint8 alpha = 255) {
    SDL_SetRenderDrawColor(r, red, green, blue, alpha);
}

void drawText(SDL_Renderer *r, const std::string &text, int x, int y, int scale,
              Uint8 red, Uint8 green, Uint8 blue) {
    setColor(r, red, green, blue);
    int cursor = x;
    for (char raw : text) {
        const char c = static_cast<char>(std::toupper(static_cast<unsigned char>(raw)));
        if (c == ' ') {
            cursor += 4 * scale;
            continue;
        }
        const Glyph bits = glyph(c);
        for (int row = 0; row < 5; ++row) {
            for (int col = 0; col < 3; ++col) {
                if ((bits[row] & (1u << (2 - col))) == 0) continue;
                SDL_Rect pixel{cursor + col * scale, y + row * scale, scale, scale};
                SDL_RenderFillRect(r, &pixel);
            }
        }
        cursor += 4 * scale;
    }
}

void drawScreen(SDL_Renderer *r, int width, int height) {
    setColor(r, 5, 15, 10);
    SDL_RenderClear(r);

    setColor(r, 20, 220, 90);
    SDL_Rect top{0, 0, width, std::max(5, height / 90)};
    SDL_RenderFillRect(r, &top);

    const int scale = std::clamp(width / 260, 2, 7);
    const int titleWidth = 30 * 4 * scale;
    drawText(r, "BEN 10 PROTECTOR OF EARTH",
             std::max(12, (width - titleWidth) / 2), height / 5, scale, 235, 245, 238);

    const int cx = width / 2;
    const int cy = height / 2 - scale * 2;
    const int radius = std::max(26, std::min(width, height) / 9);
    setColor(r, 13, 70, 36);
    SDL_Rect ring{cx - radius, cy - radius, radius * 2, radius * 2};
    SDL_RenderDrawRect(r, &ring);
    SDL_Rect ring2{cx - radius + 5, cy - radius + 5, radius * 2 - 10, radius * 2 - 10};
    SDL_RenderDrawRect(r, &ring2);
    setColor(r, 20, 220, 90);
    SDL_Rect core{cx - radius / 3, cy - radius / 3, radius * 2 / 3, radius * 2 / 3};
    SDL_RenderFillRect(r, &core);

    const std::string line1 = "PS2 RUNTIME LINKED";
    drawText(r, line1, std::max(12, (width - static_cast<int>(line1.size()) * 4 * scale) / 2),
             cy + radius + scale * 3, scale, 20, 230, 95);

    const std::string line2 = "ANDROID NDK + SDL HOST CHECKED";
    drawText(r, line2, std::max(12, (width - static_cast<int>(line2.size()) * 4 * scale) / 2),
             cy + radius + scale * 11, std::max(2, scale - 1), 210, 220, 214);

    const std::string line3 = "NO GAME PROFILE - GAMEPLAY NOT INCLUDED";
    drawText(r, line3, std::max(12, (width - static_cast<int>(line3.size()) * 4 * std::max(2, scale - 1)) / 2),
             height - scale * 11, std::max(2, scale - 1), 240, 190, 90);

    SDL_RenderPresent(r);
}

} // namespace

int main(int, char **) {
    if (SDL_Init(SDL_INIT_VIDEO | SDL_INIT_AUDIO | SDL_INIT_GAMECONTROLLER) != 0) {
        SDL_Log("SDL_Init failed: %s", SDL_GetError());
        return 1;
    }

    SDL_SetHint(SDL_HINT_ORIENTATIONS, "LandscapeLeft LandscapeRight");
    SDL_Window *window = SDL_CreateWindow(
        "Ben 10: Protector of Earth - Android test",
        SDL_WINDOWPOS_CENTERED, SDL_WINDOWPOS_CENTERED,
        960, 540, SDL_WINDOW_SHOWN | SDL_WINDOW_RESIZABLE);

    if (!window) {
        SDL_Log("SDL_CreateWindow failed: %s", SDL_GetError());
        SDL_Quit();
        return 2;
    }

    SDL_Renderer *renderer = SDL_CreateRenderer(window, -1, SDL_RENDERER_ACCELERATED | SDL_RENDERER_PRESENTVSYNC);
    if (!renderer) renderer = SDL_CreateRenderer(window, -1, 0);
    if (!renderer) {
        SDL_Log("SDL_CreateRenderer failed: %s", SDL_GetError());
        SDL_DestroyWindow(window);
        SDL_Quit();
        return 3;
    }

    bool running = true;
    while (running) {
        SDL_Event event;
        while (SDL_PollEvent(&event)) {
            if (event.type == SDL_QUIT) running = false;
            if (event.type == SDL_KEYDOWN && (event.key.keysym.sym == SDLK_ESCAPE || event.key.keysym.sym == SDLK_AC_BACK))
                running = false;
        }
        int width = 0, height = 0;
        SDL_GetRendererOutputSize(renderer, &width, &height);
        drawScreen(renderer, width, height);
        SDL_Delay(16);
    }

    SDL_DestroyRenderer(renderer);
    SDL_DestroyWindow(window);
    SDL_Quit();
    return 0;
}
