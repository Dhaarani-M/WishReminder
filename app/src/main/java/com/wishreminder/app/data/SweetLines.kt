package com.wishreminder.app.data

/** Original wish lines. Each person gets a different one where possible. */
object SweetLines {

    val birthday = listOf(
        "Happy Birthday {name}! 🎂 May this year bring you as much joy as you bring to everyone around you.",
        "Wishing you a day as bright as your smile, {name}. Happy Birthday! ✨",
        "Happy Birthday {name}! 🌸 Here's to new adventures, big laughs and dreams coming true.",
        "Another year wiser, kinder and more wonderful. Happy Birthday {name}! 🥳",
        "{name}, may your heart be light, your days be sweet and your cake be huge. Happy Birthday! 🍰",
        "Cheers to you, {name}! 🥂 May this birthday be the start of your best year yet.",
        "Happy Birthday {name}! 💫 The world is a little brighter because you're in it.",
        "Sending you sunshine, smiles and lots of love on your special day, {name}. 🌞",
        "Happy Birthday {name}! 🎈 May every wish you make today find its way to you.",
        "To someone who makes life so much more fun – Happy Birthday {name}! Have an amazing day. 🎉",
        "{name}, thank you for simply being you. Wishing you a birthday full of love and laughter. ❤️",
        "Happy Birthday {name}! 🌟 May your year be filled with good health, happiness and success.",
        "Some people make the world special just by being in it. You're one of them, {name}. Happy Birthday! 💐",
        "Happy Birthday {name}! 🎁 Hope today wraps you in joy and ties it up with a bow.",
        "Wishing you endless reasons to smile this year, {name}. Happy Birthday! 😊",
        "Happy Birthday {name}! 🕯️ Make a wish, blow the candles, and let the magic begin.",
        "May your birthday be as beautiful and one-of-a-kind as you are, {name}. 🌷",
        "Happy Birthday {name}! 🎶 Dance a little, laugh a lot and celebrate yourself today.",
        "Here's to the memories we've made and the many more to come. Happy Birthday {name}! 📸",
        "Happy Birthday {name}! 🌈 May life give you a thousand reasons to be happy.",
        "On your special day, {name}, I hope you feel how loved you truly are. Happy Birthday! 💛",
        "Happy Birthday {name}! ☕ Here's to slow mornings, sweet surprises and a year full of wins.",
    )

    val anniversary = listOf(
        "Happy {nth} Anniversary {name}! 💍 Your love story is the sweetest one we know.",
        "Wishing you both a lifetime of love and laughter. Happy Anniversary {name}! 💐",
        "Happy Anniversary {name}! ❤️ May your bond grow stronger with every passing year.",
        "Two hearts, one beautiful journey. Happy Anniversary {name}! 🌹",
        "Happy Anniversary {name}! 🥂 Here's to many more years of togetherness and joy.",
        "Your love is an inspiration to everyone around you. Happy Anniversary {name}! ✨",
        "Happy {nth} Anniversary {name}! 🌸 May your home always be filled with love and laughter.",
        "Cheers to love, trust and all the beautiful memories. Happy Anniversary {name}! 💞",
        "Happy Anniversary {name}! 🕊️ Wishing you peace, happiness and forever together.",
        "Every year together is a gift. Happy Anniversary {name}, with lots of love! 🎁",
        "Happy Anniversary {name}! 💫 May your love keep shining brighter every single day.",
        "To the perfect pair – Happy Anniversary {name}! Thank you for showing us what true love looks like. ❤️",
    )

    fun linesFor(type: OccasionType) =
        if (type == OccasionType.ANNIVERSARY) anniversary else birthday

    fun isStock(message: String) = message in birthday || message in anniversary

    /** Picks a line nobody else uses yet (falls back to any line other than [exclude]). */
    fun pickUnique(type: OccasionType, used: Collection<String>, exclude: String? = null): String {
        val pool = linesFor(type)
        val fresh = pool.filter { it !in used && it != exclude }
        return fresh.ifEmpty { pool.filter { it != exclude } }.ifEmpty { pool }.random()
    }
}
