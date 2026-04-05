package com.example;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public class PixelPuzzleHud {

    public static boolean isOpen = false;
    public static boolean fileWindowOpen = false;
    public static String selectedIcon = null;

    // 스위치 상태 (정답: sw1=ON, sw2=OFF, sw3=ON)
    public static boolean sw1 = false;
    public static boolean sw2 = false;
    public static boolean sw3 = false;

    static final int WIN_W   = 280;
    static final int WIN_H   = 215;
    static final int TITLE_H = 20;

    public static void register() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("modid", "pixel_puzzle_hud"), new HudElement() {
            @Override
            public void extractRenderState(GuiGraphicsExtractor extractor, DeltaTracker tracker) {
                if (isOpen) render(extractor);
            }
        });
    }

    private static void render(GuiGraphicsExtractor context) {
        int sw = context.guiWidth();
        int sh = context.guiHeight();

        // 배경 + 격자
        context.fill(0, 0, sw, sh, 0xFF0d0d1a);
        for (int x = 0; x < sw; x += 40) context.fill(x, 0, x + 1, sh, 0xFF111122);
        for (int y = 0; y < sh; y += 40) context.fill(0, y, sw, y + 1, 0xFF111122);

        // 태스크바
        context.fill(0, sh - 32, sw, sh, 0xFF1a1a2e);
        context.fill(0, sh - 33, sw, sh - 32, 0xFF4444aa);

        // 아이콘
        drawIcon(context, 60, sh / 2 - 80, "FILE".equals(selectedIcon));
        drawIcon(context, 60, sh / 2,       "NOTE".equals(selectedIcon));
        drawIcon(context, 60, sh / 2 + 80,  "PROG".equals(selectedIcon));

        // FILE 창
        if (fileWindowOpen) drawWindow(context, sw, sh);
    }

    private static void drawIcon(GuiGraphicsExtractor ctx, int x, int y, boolean selected) {
        int bg     = selected ? 0xFF5a5a9a : 0xFF3a3a6a;
        int border = selected ? 0xFFaaaaff : 0xFF6666cc;
        int inner  = selected ? 0xFF6a6aaa : 0xFF4a4a8a;
        int bar    = selected ? 0xFF4a4a7a : 0xFF2a2a5a;

        ctx.fill(x,      y,      x + 48, y + 48, bg);
        ctx.fill(x,      y,      x + 48, y + 1,  border);
        ctx.fill(x,      y,      x + 1,  y + 48, border);
        ctx.fill(x + 47, y,      x + 48, y + 48, border);
        ctx.fill(x,      y + 47, x + 48, y + 48, border);
        ctx.fill(x + 8,  y + 8,  x + 40, y + 32, inner);
        ctx.fill(x + 8,  y + 35, x + 40, y + 42, bar);
    }

    // ──────────────────────────────────────────
    //  창 렌더링  (SVG circuit2_new.svg 기반 레이아웃)
    // ──────────────────────────────────────────
    // 전구 중심 좌표 (wx/wy 기준)
    private static final int B1_CX = 52,  B1_CY = 46;   // 상단 좌측 전구
    private static final int B2_CX = 192, B2_CY = 46;   // 상단 우측 전구
    private static final int B3_CX = 192, B3_CY = 163;  // 하단 전구 (SW2 우측)
    // 스위치 중심 x, 공통 y  (24×12 px)
    private static final int SW1_CX = 72,  SW2_CX = 140, SW3_CX = 208;
    private static final int SW_CY  = 94;
    // 전선 꺾임 높이
    private static final int HI_Y = 66;   // 상단 수평 전선 y
    private static final int LO_Y = 146;  // 하단 수평 전선 y

    private static void drawWindow(GuiGraphicsExtractor ctx, int sw, int sh) {
        int wx = sw / 2 - WIN_W / 2;
        int wy = sh / 2 - WIN_H / 2;

        // 그림자
        ctx.fill(wx + 4, wy + 4, wx + WIN_W + 4, wy + WIN_H + 4, 0x99000000);
        // 창 배경
        ctx.fill(wx, wy, wx + WIN_W, wy + WIN_H, 0xFF12121f);
        // 테두리
        ctx.fill(wx,           wy,           wx + WIN_W,     wy + 1,      0xFF4444aa);
        ctx.fill(wx,           wy,           wx + 1,         wy + WIN_H,  0xFF4444aa);
        ctx.fill(wx + WIN_W-1, wy,           wx + WIN_W,     wy + WIN_H,  0xFF4444aa);
        ctx.fill(wx,           wy + WIN_H-1, wx + WIN_W,     wy + WIN_H,  0xFF4444aa);
        // 제목 표시줄
        ctx.fill(wx+1, wy+1,       wx+WIN_W-1, wy+TITLE_H,   0xFF2a2a5a);
        ctx.fill(wx+1, wy+TITLE_H, wx+WIN_W-1, wy+TITLE_H+1, 0xFF4444aa);
        drawPixelText(ctx, "FILE_01", wx+8, wy+7, 0xFFaaaadd);
        // 닫기 버튼
        int bx = wx + WIN_W - 18;
        int by = wy + 2;
        ctx.fill(bx,    by,    bx+16, by+16, 0xFF8b0000);
        ctx.fill(bx,    by,    bx+16, by+1,  0xFFcc2222);
        drawPixelX(ctx, bx+3, by+3);

        // ── 회로 퍼즐 ──────────────────────────────────────────────
        // 전구 목표 상태 (고정 — 플레이어가 스위치로 재현해야 할 상태)
        // B1=ON, B2=ON, B3=ON  → 정답: SW1=ON, SW2=OFF, SW3=ON
        final boolean B1_TARGET = true;
        final boolean B2_TARGET = true;
        final boolean B3_TARGET = true;

        // 현재 회로 상태 (스위치 기반, 전선 색에만 사용)
        boolean c1on   = sw1;
        boolean c2on   = sw3;
        boolean solved = sw1 && !sw2 && sw3;

        int wOff = 0xFF1a3a1a;
        int wOn  = 0xFF33dd33;

        // 절대 좌표
        int b1x = wx + B1_CX, b1y = wy + B1_CY;
        int b2x = wx + B2_CX, b2y = wy + B2_CY;
        int b3x = wx + B3_CX, b3y = wy + B3_CY;
        int s1x = wx + SW1_CX, s2x = wx + SW2_CX, s3x = wx + SW3_CX;
        int sy  = wy + SW_CY;
        int hiY = wy + HI_Y;
        int loY = wy + LO_Y;

        // ①  전선: B1 ↔ SW1
        ctx.fill(b1x-1, b1y+7, b1x+1, hiY,    c1on ? wOn : wOff);
        ctx.fill(b1x-1, hiY-1, s1x+1, hiY+1,  c1on ? wOn : wOff);
        ctx.fill(s1x-1, hiY-1, s1x+1, sy-6,   c1on ? wOn : wOff);

        // ②  전선: B2 ↔ SW3
        ctx.fill(b2x-1, b2y+7, b2x+1, hiY,    c2on ? wOn : wOff);
        ctx.fill(b2x-1, hiY-1, s3x+1, hiY+1,  c2on ? wOn : wOff);
        ctx.fill(s3x-1, hiY-1, s3x+1, sy-6,   c2on ? wOn : wOff);

        // ③  수평 버스: SW1─SW2 / SW2─SW3
        ctx.fill(s1x+12, sy-1, s2x-12, sy+1,  sw1 ? wOn : wOff);
        ctx.fill(s2x+12, sy-1, s3x-12, sy+1,  sw3 ? wOn : wOff);

        // ④  전선: SW2 ↔ B3
        ctx.fill(s2x-1, sy+6,  s2x+1, loY,    solved ? wOn : wOff);
        ctx.fill(s2x-1, loY-1, b3x+1, loY+1,  solved ? wOn : wOff);
        ctx.fill(b3x-1, loY-1, b3x+1, b3y-7,  solved ? wOn : wOff);

        // 전구: 항상 목표 상태(고정)로 표시
        drawBulb(ctx, b1x-6, b1y-7, B1_TARGET);
        drawBulb(ctx, b2x-6, b2y-7, B2_TARGET);
        drawBulb(ctx, b3x-6, b3y-7, B3_TARGET);

        // 스위치 (top-left = center - 12, center - 6)
        drawSwitch(ctx, s1x-12, sy-6, sw1);
        drawSwitch(ctx, s2x-12, sy-6, sw2);
        drawSwitch(ctx, s3x-12, sy-6, sw3);

        // 스위치 레이블 (스위치 위에 표시)
        drawPixelText(ctx, "SW1", s1x-6, sy-14, 0xFF8888cc);
        drawPixelText(ctx, "SW2", s2x-6, sy-14, 0xFF8888cc);
        drawPixelText(ctx, "SW3", s3x-6, sy-14, 0xFF8888cc);

        // 전구 레이블
        drawPixelText(ctx, "B1", b1x-4, b1y+9,  0xFF666688);
        drawPixelText(ctx, "B2", b2x-4, b2y+9,  0xFF666688);
        drawPixelText(ctx, "B3", b3x-4, b3y+9,  0xFF666688);

        // 클리어 메시지
        if (solved) {
            ctx.fill(wx+84, wy+187, wx+196, wy+200, 0xFF0d2a0d);
            ctx.fill(wx+84, wy+187, wx+196, wy+188, 0xFF44ff44);
            drawPixelText(ctx, "CLEAR", wx+102, wy+190, 0xFF44ff44);
        }
    }

    /** 스위치 클릭 히트 테스트. 1·2·3 반환, 해당 없으면 0 */
    public static int getSwitchClicked(double mx, double my, int guiW, int guiH) {
        if (!fileWindowOpen) return 0;
        int wx = guiW / 2 - WIN_W / 2;
        int wy = guiH / 2 - WIN_H / 2;
        int sy1 = wy + SW_CY - 6;
        int sy2 = wy + SW_CY + 6;
        if (mx >= wx+SW1_CX-12 && mx < wx+SW1_CX+12 && my >= sy1 && my < sy2) return 1;
        if (mx >= wx+SW2_CX-12 && mx < wx+SW2_CX+12 && my >= sy1 && my < sy2) return 2;
        if (mx >= wx+SW3_CX-12 && mx < wx+SW3_CX+12 && my >= sy1 && my < sy2) return 3;
        return 0;
    }

    /** 닫기 버튼 히트 테스트 (GUI 좌표) */
    public static boolean isCloseButtonHit(double mx, double my, int sw, int sh) {
        int wx = sw / 2 - WIN_W / 2;
        int wy = sh / 2 - WIN_H / 2;
        int bx = wx + WIN_W - 18;
        int by = wy + 2;
        return mx >= bx && mx < bx + 16 && my >= by && my < by + 16;
    }

    // ──────────────────────────────────────────
    //  전구 / 스위치
    // ──────────────────────────────────────────

    /** 전구 (12×14 px). lit=true 이면 노란 빛 */
    private static void drawBulb(GuiGraphicsExtractor ctx, int x, int y, boolean lit) {
        int c    = lit ? 0xFFffee44 : 0xFF44445a;
        int base = lit ? 0xFF998844 : 0xFF333344;
        // 글로우 배경 (점등 시)
        if (lit) ctx.fill(x - 3, y - 3, x + 15, y + 17, 0x44ffee00);
        // 전구 돔 (12 wide)
        ctx.fill(x + 2, y,     x + 10, y + 2,  c);
        ctx.fill(x + 1, y + 2, x + 11, y + 4,  c);
        ctx.fill(x,     y + 4, x + 12, y + 6,  c);
        ctx.fill(x + 1, y + 6, x + 11, y + 8,  c);
        ctx.fill(x + 2, y + 8, x + 10, y + 10, c);
        // 필라멘트
        ctx.fill(x + 4, y + 10, x + 8, y + 11, c);
        // 베이스
        ctx.fill(x + 3, y + 11, x + 9, y + 13, base);
        ctx.fill(x + 4, y + 13, x + 8, y + 14, base);
    }

    /** 스위치 (24×12 px). on=true 이면 레버가 오른쪽(녹색) */
    private static void drawSwitch(GuiGraphicsExtractor ctx, int x, int y, boolean on) {
        // 배경
        ctx.fill(x,      y,      x + 24, y + 12, on ? 0xFF1a2e1a : 0xFF1a1a2e);
        // 테두리
        ctx.fill(x,      y,      x + 24, y + 1,  0xFF6666cc);
        ctx.fill(x,      y,      x + 1,  y + 12, 0xFF6666cc);
        ctx.fill(x + 23, y,      x + 24, y + 12, 0xFF6666cc);
        ctx.fill(x,      y + 11, x + 24, y + 12, 0xFF6666cc);
        // 트랙 홈
        ctx.fill(x + 2,  y + 4,  x + 22, y + 8,  0xFF0a0a1a);
        // 레버
        if (on) {
            ctx.fill(x + 13, y + 2, x + 22, y + 10, 0xFF44cc44); // 오른쪽 = ON
        } else {
            ctx.fill(x + 2,  y + 2, x + 11, y + 10, 0xFF666688); // 왼쪽 = OFF
        }
    }

    // ──────────────────────────────────────────
    //  픽셀 드로잉 유틸
    // ──────────────────────────────────────────
    private static void drawPixelX(GuiGraphicsExtractor ctx, int x, int y) {
        for (int i = 0; i < 10; i++) {
            ctx.fill(x + i,      y + i,     x + i + 1,     y + i + 1,     0xFFFFFFFF);
            ctx.fill(x + 9 - i,  y + i,     x + 10 - i,    y + i + 1,     0xFFFFFFFF);
        }
    }

    // 3×5 픽셀 폰트 (비트맵, 각 행 3비트 MSB)
    private static final String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789_ ";
    private static final int[][] FONT = {
        {2,5,7,5,5},  // A
        {6,5,6,5,6},  // B
        {3,4,4,4,3},  // C
        {6,5,5,5,6},  // D
        {7,4,6,4,7},  // E
        {7,4,6,4,4},  // F
        {3,4,5,5,3},  // G
        {5,5,7,5,5},  // H
        {7,2,2,2,7},  // I
        {1,1,1,5,2},  // J
        {5,5,6,5,5},  // K
        {4,4,4,4,7},  // L
        {7,7,5,5,5},  // M
        {7,5,5,5,5},  // N
        {2,5,5,5,2},  // O
        {6,5,6,4,4},  // P
        {2,5,5,3,1},  // Q
        {6,5,6,5,5},  // R
        {3,4,2,1,6},  // S
        {7,2,2,2,2},  // T
        {5,5,5,5,2},  // U
        {5,5,5,2,2},  // V
        {5,5,7,7,5},  // W
        {5,5,2,5,5},  // X
        {5,5,2,2,2},  // Y
        {7,1,2,4,7},  // Z
        {2,5,5,5,2},  // 0
        {2,6,2,2,7},  // 1
        {6,1,2,4,7},  // 2
        {6,1,2,1,6},  // 3
        {5,5,7,1,1},  // 4
        {7,4,6,1,6},  // 5
        {3,4,6,5,2},  // 6
        {7,1,1,1,1},  // 7
        {2,5,2,5,2},  // 8
        {2,5,3,1,2},  // 9
        {0,0,0,0,7},  // _
        {0,0,0,0,0},  // (space)
    };

    private static void drawPixelText(GuiGraphicsExtractor ctx, String text, int sx, int sy, int color) {
        int cx = sx;
        for (char c : text.toCharArray()) {
            int idx = CHARS.indexOf(c);
            if (idx < 0) { cx += 4; continue; }
            int[] g = FONT[idx];
            for (int row = 0; row < 5; row++) {
                int bits = g[row];
                for (int col = 0; col < 3; col++) {
                    if ((bits & (4 >> col)) != 0)
                        ctx.fill(cx + col, sy + row, cx + col + 1, sy + row + 1, color);
                }
            }
            cx += 4;
        }
    }
}
