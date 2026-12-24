package dev.littlegrove.learn

/** Each story follows a concrete example of the same calculation. The child
 * decides which way the quantity changes before seeing the operation. */
data class NumberStory(
    val picture: String,
    val start: Int,
    val operation: Kind,
    val change: Int,
    val first: String,
    val second: String,
) {
    val fact get() = Exercise(operation, "$start:$change")
}

val numberStories = linkedMapOf(
    "play" to NumberStory("ball", 1, Kind.ADD, 1, "Pip has 1 ball.", "Ollie brings 1 more."),
    "pond" to NumberStory("fish", 2, Kind.SUBTRACT, 1, "2 fish swim together.", "1 swims away."),
    "snack" to NumberStory("apple", 2, Kind.ADD, 1, "Maple has 2 apples.", "Pip gives her 1 more."),
    "wind" to NumberStory("leaf", 3, Kind.SUBTRACT, 2, "A twig has 3 leaves.", "2 blow away."),
    "cats" to NumberStory("cat", 2, Kind.ADD, 2, "2 cats sit on a mat.", "2 more cats join them."),
    "sky" to NumberStory("kite", 4, Kind.SUBTRACT, 1, "4 kites fly high.", "1 comes down."),
    "tea" to NumberStory("cup", 3, Kind.ADD, 2, "Ollie sets out 3 cups.", "Clover adds 2 more."),
    "nest" to NumberStory("egg", 5, Kind.SUBTRACT, 5, "A nest has 5 eggs.", "All 5 hatch."),
    "park" to NumberStory("dog", 3, Kind.ADD, 3, "3 dogs play in the park.", "3 more run over to play."),
    "garden" to NumberStory("bug", 7, Kind.SUBTRACT, 2, "7 bugs sit on a leaf.", "2 crawl away."),
    "party" to NumberStory("hat", 5, Kind.ADD, 5, "Pip has 5 hats.", "Maple brings 5 more."),
    "picnic" to NumberStory("nut", 10, Kind.SUBTRACT, 6, "Clover packs 10 nuts.", "She eats 6 of them."),
)
