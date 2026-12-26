from kivy.app import App
from kivy.uix.boxlayout import BoxLayout
from kivy.uix.label import Label
from kivy.uix.button import Button
from kivy.graphics import Color, RoundedRectangle
from kivy.core.window import Window
from kivy.clock import Clock
from jnius import autoclass, cast
from android import activity
import threading
import time

Window.clearcolor = (0.07, 0.08, 0.11, 1)

PythonActivity = autoclass('org.kivy.android.PythonActivity')
Context = autoclass('android.content.Context')
Intent = autoclass('android.content.Intent')
Uri = autoclass('android.net.Uri')
Settings = autoclass('android.provider.Settings')
MediaProjectionManager = autoclass('android.media.projection.MediaProjectionManager')
AutoClickService = autoclass('org.bot.jhclicker.AutoClickService')
ScreenScanner = autoclass('org.bot.jhclicker.ScreenScanner')
FloatingOverlay = autoclass('org.bot.jhclicker.FloatingOverlay')

REQUEST_MEDIA_PROJECTION = 1001

class ModernButton(Button):
    def __init__(self, bg_color=(0.2, 0.4, 0.8, 1), **kwargs):
        super().__init__(**kwargs)
        self.background_normal = ''
        self.background_down = ''
        self.background_color = (0, 0, 0, 0)
        self.bg_color = bg_color
        self.bold = True
        self.font_size = '15sp'
        self.bind(pos=self.update_canvas, size=self.update_canvas)

    def update_canvas(self, *args):
        self.canvas.before.clear()
        with self.canvas.before:
            Color(*self.bg_color)
            RoundedRectangle(pos=self.pos, size=self.size, radius=[14])

class PermissionCard(BoxLayout):
    def __init__(self, title, desc, btn_text, btn_color, callback, **kwargs):
        super().__init__(orientation='horizontal', padding=[20, 12], spacing=15, **kwargs)
        self.bind(pos=self.update_bg, size=self.update_bg)

        text_box = BoxLayout(orientation='vertical', size_hint_x=0.65)
        self.title_lbl = Label(
            text=f"[color=#EF4444]●[/color]  {title}",
            markup=True,
            bold=True,
            font_size='16sp',
            halign='left',
            valign='middle'
        )
        self.title_lbl.bind(size=self.title_lbl.setter('text_size'))

        desc_lbl = Label(
            text=desc,
            color=(0.6, 0.65, 0.75, 1),
            font_size='12sp',
            halign='left',
            valign='middle'
        )
        desc_lbl.bind(size=desc_lbl.setter('text_size'))

        text_box.add_widget(self.title_lbl)
        text_box.add_widget(desc_lbl)
        self.add_widget(text_box)

        self.action_btn = ModernButton(text=btn_text, bg_color=btn_color, size_hint_x=0.35)
        self.action_btn.bind(on_press=callback)
        self.add_widget(self.action_btn)

    def set_active(self, title):
        self.title_lbl.text = f"[color=#10B981]●[/color]  {title}"
        self.action_btn.text = "ГОТОВО"
        self.action_btn.bg_color = (0.15, 0.55, 0.35, 1)
        self.action_btn.update_canvas()

    def update_bg(self, *args):
        self.canvas.before.clear()
        with self.canvas.before:
            Color(0.11, 0.13, 0.18, 1)
            RoundedRectangle(pos=self.pos, size=self.size, radius=[16])

class MainSetupUI(BoxLayout):
    def __init__(self, **kwargs):
        super().__init__(orientation='vertical', padding=[25, 20], spacing=12, **kwargs)
        self.screen_granted = False

        header = BoxLayout(orientation='vertical', size_hint_y=0.18)
        title = Label(text='JUNGLE HEAT  [color=#3B82F6]SMART BOT[/color]', markup=True, bold=True, font_size='22sp')
        sub = Label(text='Автоматический фарм атак с осмотром базы и поиском зеленых зон', color=(0.58, 0.64, 0.72, 1), font_size='13sp')
        header.add_widget(title)
        header.add_widget(sub)
        self.add_widget(header)

        self.card1 = PermissionCard("Поверх всех окон", "Плавающая панель управления поверх игры", "ВКЛЮЧИТЬ", (0.85, 0.45, 0.1, 1), self.req_overlay)
        self.add_widget(self.card1)

        self.card2 = PermissionCard("Служба автокликов", "Клики по кнопкам и свайпы для осмотра базы", "НАСТРОИТЬ", (0.23, 0.51, 0.96, 1), self.req_accessibility)
        self.add_widget(self.card2)

        self.card3 = PermissionCard("Зрение бота (Экран)", "Поиск светло-зеленой травы и кнопок боя", "РАЗРЕШИТЬ", (0.55, 0.25, 0.85, 1), self.req_screen)
        self.add_widget(self.card3)

        self.launch_btn = ModernButton(text='ЗАПУСТИТЬ ПЛАВАЮЩУЮ ПАНЕЛЬ', bg_color=(0.06, 0.72, 0.5, 1), size_hint_y=0.16)
        self.launch_btn.bind(on_press=self.launch_overlay)
        self.add_widget(self.launch_btn)

        self.status = Label(text='Статус: Выдайте все 3 разрешения выше', color=(0.7, 0.75, 0.8, 1), font_size='13sp', size_hint_y=0.08)
        self.add_widget(self.status)

        activity.bind(on_activity_result=self.on_activity_result)
        Clock.schedule_interval(self.check_permissions, 1.5)
        threading.Thread(target=self.bot_engine, daemon=True).start()

    def check_permissions(self, dt):
        if Settings.canDrawOverlays(PythonActivity.mActivity):
            self.card1.set_active("Поверх всех окон")
        if AutoClickService.instance is not None:
            self.card2.set_active("Служба автокликов")
        if self.screen_granted:
            self.card3.set_active("Зрение бота (Экран)")

    def req_overlay(self, instance):
        if not Settings.canDrawOverlays(PythonActivity.mActivity):
            intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + PythonActivity.mActivity.getPackageName()))
            PythonActivity.mActivity.startActivity(intent)

    def req_accessibility(self, instance):
        intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        PythonActivity.mActivity.startActivity(intent)

    def req_screen(self, instance):
        mpm = cast(MediaProjectionManager, PythonActivity.mActivity.getSystemService(Context.MEDIA_PROJECTION_SERVICE))
        PythonActivity.mActivity.startActivityForResult(mpm.createScreenCaptureIntent(), REQUEST_MEDIA_PROJECTION)

    def on_activity_result(self, request_code, result_code, intent):
        if request_code == REQUEST_MEDIA_PROJECTION and result_code == -1:
            ScreenScanner.setup(PythonActivity.mActivity, result_code, intent)
            self.screen_granted = True
            self.status.text = 'Все системы готовы! Жмите зеленую кнопку.'

    def launch_overlay(self, instance):
        if Settings.canDrawOverlays(PythonActivity.mActivity):
            FloatingOverlay.show(PythonActivity.mActivity)
            self.status.text = 'Панель активна! Сворачивайте приложение и открывайте Jungle Heat.'
        else:
            self.status.text = 'Ошибка: Сначала разрешите показ поверх окон (пункт 1)!'

    def tap_percent(self, pct_x, pct_y):
        w = ScreenScanner.getScreenWidth()
        h = ScreenScanner.getScreenHeight()
        if w > 0 and h > 0:
            AutoClickService.performClick(w * pct_x, h * pct_y)

    def inspect_base_swipe(self, step):
        w = ScreenScanner.getScreenWidth()
        h = ScreenScanner.getScreenHeight()
        if w <= 0 or h <= 0:
            return
        swipes = [
            (0.35, 0.35, 0.70, 0.65),
            (0.70, 0.45, 0.30, 0.45),
            (0.50, 0.65, 0.50, 0.25),
            (0.30, 0.50, 0.70, 0.50),
        ]
        s = swipes[step % len(swipes)]
        AutoClickService.performSwipe(w * s[0], h * s[1], w * s[2], h * s[3], 450)
        time.sleep(0.8)

    def bot_engine(self):
        while True:
            if not FloatingOverlay.isRunning:
                time.sleep(0.5)
                continue

            max_loops = FloatingOverlay.maxLoops
            if max_loops > 0 and FloatingOverlay.currentLoop >= max_loops:
                FloatingOverlay.stopFromBot()
                continue

            FloatingOverlay.currentLoop += 1

            # 1. Кнопка "Атака!" (92.5%, 88%)
            self.tap_percent(0.925, 0.88)
            time.sleep(1.5)

            # 2. Кнопка "Найти противника" (28.5%, 33%)
            for _ in range(10):
                if not FloatingOverlay.isRunning: break
                if ScreenScanner.hasGreenButtonAt(0.285, 0.33):
                    self.tap_percent(0.285, 0.33)
                    break
                time.sleep(0.5)

            # 3. Ждем загрузки базы противника (кнопка "Следующий" 88%, 65%)
            for _ in range(25):
                if not FloatingOverlay.isRunning: break
                if ScreenScanner.hasGreenButtonAt(0.88, 0.65):
                    break
                time.sleep(0.5)

            time.sleep(0.8)

            # 4. Выбираем первый слот с войсками (8.5%, 87%)
            self.tap_percent(0.085, 0.87)
            time.sleep(0.4)

            # 5. Осмотр базы свайпами, если в кадре нет светло-зеленой травы
            zone = ScreenScanner.findLightGreenZone()
            swipe_step = 0
            while zone is None and swipe_step < 8 and FloatingOverlay.isRunning:
                self.inspect_base_swipe(swipe_step)
                swipe_step += 1
                zone = ScreenScanner.findLightGreenZone()

            # 6. Высаживаем войска
            troops = FloatingOverlay.troopsCount
            delay = FloatingOverlay.clickDelay
            for _ in range(troops):
                if not FloatingOverlay.isRunning: break
                current_zone = ScreenScanner.findLightGreenZone()
                if current_zone is not None:
                    AutoClickService.performClick(current_zone[0], current_zone[1])
                elif zone is not None:
                    AutoClickService.performClick(zone[0], zone[1])
                time.sleep(delay)

            # 7. Ждем окончания боя и нажимаем "Домой" (50%, 84%)
            for _ in range(180):
                if not FloatingOverlay.isRunning: break
                if ScreenScanner.hasGreenButtonAt(0.50, 0.84):
                    time.sleep(1.0)
                    self.tap_percent(0.50, 0.84)
                    break
                time.sleep(0.5)

            time.sleep(4.0)

class JHBotApp(App):
    def build(self):
        return MainSetupUI()

if __name__ == '__main__':
    JHBotApp().run()
