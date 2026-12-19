"""Generate the two independently rotating pixel-art layers of the ascension seal."""
from math import cos, sin, tau
from pathlib import Path
from PIL import Image, ImageDraw

OUT = Path("src/main/resources/assets/sevenstars/textures/entity")
SIZE = 512
GOLD = (255, 188, 77, 255)
IVORY = (255, 250, 197, 255)
JADE = (126, 255, 232, 255)
WHITE = (255, 255, 249, 255)


def polar(angle, radius, offset=0):
    return (round(256 + radius*cos(angle)-offset*sin(angle)),
            round(256 + radius*sin(angle)+offset*cos(angle)))


def ring(pen, radius, ink, width):
    pen.ellipse((256-radius, 256-radius, 256+radius, 256+radius), outline=ink, width=width)


def band(pen, angle, points, ink, width):
    pen.line([polar(angle, r, x) for r,x in points], fill=ink, width=width, joint="curve")


def rim():
    image = Image.new("RGBA", (SIZE,SIZE))
    pen = ImageDraw.Draw(image)
    ring(pen,241,(255,126,35,55),12)
    for radius,width,ink in [(249,2,GOLD),(240,4,IVORY),(222,2,GOLD),(175,4,GOLD),
                             (167,2,IVORY),(144,2,GOLD)]:
        ring(pen,radius,ink,width)
    for i in range(112):
        angle = i*tau/112
        band(pen,angle,[(222,0),(238 if i%4==0 else 231,0)],IVORY if i%4==0 else GOLD,3)
    # Earlier Heaven arrangement, with the innermost line as the bottom line of each trigram.
    for i,code in enumerate((7,3,5,1,0,4,2,6)):
        angle = (i-2)*tau/8
        for n in range(3):
            r = 184 + n*12
            if code & (1<<n):
                band(pen,angle,[(r,-28),(r,28)],IVORY,6)
            else:
                for s in (-1,1):
                    band(pen,angle,[(r,7*s),(r,28*s)],GOLD,6)
        a = angle+tau/16
        band(pen,a,[(175,0),(196,15),(222,0),(196,-15),(175,0)],GOLD,3)
        band(pen,a,[(188,0),(197,5),(207,0),(197,-5),(188,0)],IVORY,4)
        for s in (-1,1):
            band(pen,a,[(212,11*s),(212,28*s),(187,28*s),(187,18*s),(201,18*s)],GOLD,3)
    for i in range(28):
        a = i*tau/28
        band(pen,a,[(144,-16),(156,-16),(156,5),(150,5),(150,-7)],IVORY,3)
        band(pen,a,[(166,16),(153,16),(153,10)],GOLD,3)
    image.save(OUT/"azure_dragon_seal.png")


def stars():
    image = Image.new("RGBA", (SIZE,SIZE))
    pen = ImageDraw.Draw(image)
    points = [polar(i*tau/7-tau/4,207) for i in range(7)]
    ring(pen,240,JADE,3)
    ring(pen,210,(153,255,255,110),5)
    ring(pen,139,JADE,3)
    ring(pen,69,WHITE,5)
    ring(pen,55,GOLD,3)
    for i,(x,y) in enumerate(points):
        a = i*tau/7-tau/4
        pen.line([(x,y),points[(i+3)%7]],JADE,5)
        pen.line([(x,y),points[(i+2)%7]],(227,255,248,178),2)
        band(pen,a,[(135,0),(163,10),(188,0),(163,-10),(135,0)],WHITE,3)
        band(pen,a+tau/14,[(139,0),(172,-13),(240,0),(172,13),(139,0)],JADE,3)
        band(pen,a,[(69,0),(92,11),(118,0),(92,-11),(69,0)],GOLD,4)
    for x,y in points:
        pen.ellipse((x-24,y-24,x+24,y+24),fill=(19,99,109,205),outline=GOLD,width=4)
        pen.ellipse((x-18,y-18,x+18,y+18),outline=WHITE,width=2)
        pen.polygon([(x,y-19),(x+5,y-5),(x+17,y),(x+5,y+5),
                     (x,y+19),(x-5,y+5),(x-17,y),(x-5,y-5)],fill=IVORY)
    image.save(OUT/"azure_dragon_stars.png")


if __name__ == "__main__":
    rim()
    stars()
