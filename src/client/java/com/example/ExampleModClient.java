package com.example;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWMouseButtonCallbackI;

public class ExampleModClient implements ClientModInitializer {

    private boolean prevGPressed = false;
    private boolean prevIsOpen = false;
    private boolean callbackInstalled = false;
    private static boolean mouseButtonDown = false;

    // 더블클릭 감지용
    private static String lastClickedIcon = null;
    private static long lastClickTime = 0L;
    private static final long DOUBLE_CLICK_MS = 300L;

    @Override
    public void onInitializeClient() {
        PixelPuzzleHud.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // GLFW 마우스 버튼 콜백 설치 (최초 1회, 기존 콜백 체이닝)
            if (!callbackInstalled) {
                long win = GLFW.glfwGetCurrentContext();
                GLFWMouseButtonCallbackI prev = GLFW.glfwSetMouseButtonCallback(win, null);
                GLFW.glfwSetMouseButtonCallback(win, (w, button, action, mods) -> {
                    if (prev != null) prev.invoke(w, button, action, mods);
                    if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                        if (action == GLFW.GLFW_RELEASE) {
                            mouseButtonDown = false;
                        } else if (action == GLFW.GLFW_PRESS && !mouseButtonDown) {
                            mouseButtonDown = true;
                            if (PixelPuzzleHud.isOpen) {
                                handleIconClick(Minecraft.getInstance());
                            }
                        }
                    }
                });
                callbackInstalled = true;
            }

            if (client.player == null) return;

            long window = GLFW.glfwGetCurrentContext();

            // G키로 OS 화면 토글
            boolean currGPressed = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_G) == GLFW.GLFW_PRESS;
            if (currGPressed && !prevGPressed) {
                PixelPuzzleHud.isOpen = !PixelPuzzleHud.isOpen;
            }
            prevGPressed = currGPressed;

            // OS 화면 열림/닫힘에 따라 마우스 잠금 제어
            if (PixelPuzzleHud.isOpen != prevIsOpen) {
                if (PixelPuzzleHud.isOpen) {
                    client.mouseHandler.releaseMouse();
                } else {
                    client.mouseHandler.grabMouse();
                }
                prevIsOpen = PixelPuzzleHud.isOpen;
            }
        });
    }

    private static void handleIconClick(Minecraft client) {
        if (client.player == null) return;

        long window = GLFW.glfwGetCurrentContext();
        double[] mx = new double[1];
        double[] my = new double[1];
        GLFW.glfwGetCursorPos(window, mx, my);

        int guiW = client.getWindow().getGuiScaledWidth();
        int guiH = client.getWindow().getGuiScaledHeight();
        int screenW = client.getWindow().getWidth();
        int screenH = client.getWindow().getHeight();

        double guiX = mx[0] * guiW / screenW;
        double guiY = my[0] * guiH / screenH;

        // FILE 창이 열려있을 때: 창 내부 클릭 우선 처리
        if (PixelPuzzleHud.fileWindowOpen) {
            if (PixelPuzzleHud.isCloseButtonHit(guiX, guiY, guiW, guiH)) {
                PixelPuzzleHud.fileWindowOpen = false;
                return;
            }
            int sw = PixelPuzzleHud.getSwitchClicked(guiX, guiY, guiW, guiH);
            if (sw == 1) { PixelPuzzleHud.sw1 = !PixelPuzzleHud.sw1; return; }
            if (sw == 2) { PixelPuzzleHud.sw2 = !PixelPuzzleHud.sw2; return; }
            if (sw == 3) { PixelPuzzleHud.sw3 = !PixelPuzzleHud.sw3; return; }
            return; // 창 바깥으로 전파하지 않음
        }

        String clicked = null;
        if (isInBounds(guiX, guiY, 60, guiH / 2 - 80))  clicked = "FILE";
        else if (isInBounds(guiX, guiY, 60, guiH / 2))   clicked = "NOTE";
        else if (isInBounds(guiX, guiY, 60, guiH / 2 + 80)) clicked = "PROG";

        if (clicked == null) {
            // 빈 공간 클릭 → 선택 해제
            PixelPuzzleHud.selectedIcon = null;
            lastClickedIcon = null;
            return;
        }

        long now = System.currentTimeMillis();
        if (clicked.equals(lastClickedIcon) && (now - lastClickTime) <= DOUBLE_CLICK_MS) {
            // 더블클릭 → 창 열기
            lastClickedIcon = null;
            if ("FILE".equals(clicked)) {
                PixelPuzzleHud.fileWindowOpen = true;
            }
        } else {
            // 단일 클릭 → 선택(하이라이트)
            PixelPuzzleHud.selectedIcon = clicked;
            lastClickedIcon = clicked;
            lastClickTime = now;
        }
    }

    private static boolean isInBounds(double mx, double my, int x, int y) {
        return mx >= x && mx < x + 48 && my >= y && my < y + 48;
    }
}
