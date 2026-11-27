from PIL import Image, ImageDraw
S = 1024
img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
d = ImageDraw.Draw(img)
navy, amber, glow, white = (23, 32, 56), (255, 183, 3), (255, 224, 130), (250, 248, 243)
d.rounded_rectangle((16, 16, 1008, 1008), 220, fill=navy)
d.arc((362, 110, 662, 410), 180, 360, fill=white, width=44)          # handle
d.rounded_rectangle((300, 250, 724, 330), 30, fill=amber)            # cap
d.rounded_rectangle((260, 340, 764, 760), 130, fill=amber)           # glass
d.polygon([(420, 650), (380, 750), (530, 670)], fill=glow)
d.rounded_rectangle((345, 425, 679, 670), 90, fill=glow)             # speech bubble
for x in (430, 512, 594):
    d.ellipse((x - 28, 520, x + 28, 576), fill=navy)
d.rounded_rectangle((300, 770, 724, 860), 30, fill=amber)            # base
img.resize((256, 256), Image.LANCZOS).save("resources/logo.png")
img.save("installer/lantern.ico", sizes=[(n, n) for n in (16, 24, 32, 48, 64, 128, 256)])
