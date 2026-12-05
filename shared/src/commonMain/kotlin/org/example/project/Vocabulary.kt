package org.example.project

data class VocabularyWord(val quechua: String, val english: String, val category: String)

data class VocabularyCategory(
    val title: String,
    val words: List<VocabularyWord>,
) {
    /** Each category is completed in one full lesson. */
    val dailyLessons: List<List<VocabularyWord>>
        get() = listOf(words)
}

object Vocabulary {
    val words = listOf(
        w("Allillanchu", "How are you?", "Greetings"), w("Allillanmi", "I am fine", "Greetings"), w("Sulpayki / Añay", "Thank you", "Greetings"), w("Tupananchiskama", "See you later", "Greetings"), w("Paqarinkama", "See you tomorrow", "Greetings"), w("Ari", "Yes", "Greetings"), w("Mana", "No", "Greetings"), w("Allin", "Good", "Greetings"), w("Ama hina kaspa", "Please", "Greetings"), w("Pampachaway", "Excuse me", "Greetings"),
        w("Mama", "Mother", "Family"), w("Tayta", "Father", "Family"), w("Wawa", "Baby or child", "Family"), w("Churi", "Son", "Family"), w("Ususi", "Daughter", "Family"), w("Wawqi", "Brother", "Family"), w("Pani", "Sister", "Family"), w("Runa", "Person", "Family"), w("Warmi", "Woman", "Family"), w("Qhari", "Man", "Family"),
        w("Uma", "Head", "Body"), w("Ñawi", "Eye", "Body"), w("Rinri", "Ear", "Body"), w("Sinqa", "Nose", "Body"), w("Simi", "Mouth", "Body"), w("Kiru", "Tooth", "Body"), w("Qallu", "Tongue", "Body"), w("Maki", "Hand", "Body"), w("Chaki", "Foot", "Body"), w("Sunqu", "Heart", "Body"), w("Wiksa", "Belly", "Body"), w("Aycha", "Meat or body", "Body"),
        w("Inti", "Sun", "Nature"), w("Killa", "Moon", "Nature"), w("Quyllur", "Star", "Nature"), w("Yaku", "Water", "Nature"), w("Allpa", "Earth", "Nature"), w("Nina", "Fire", "Nature"), w("Wayra", "Wind", "Nature"), w("Urqu", "Mountain", "Nature"), w("Mayu", "River", "Nature"), w("Qucha", "Lake", "Nature"), w("Para", "Rain", "Nature"), w("Rit'i", "Snow", "Nature"), w("Sacha", "Tree", "Nature"), w("T'ika", "Flower", "Nature"),
        w("Allqu", "Dog", "Animals"), w("Misi", "Cat", "Animals"), w("Wallpa", "Chicken", "Animals"), w("Kuntur", "Condor", "Animals"), w("Puma", "Puma", "Animals"), w("Atuq", "Fox", "Animals"), w("Llama", "Llama", "Animals"), w("Paqu / Alpaka", "Alpaca", "Animals"), w("Wik'uña", "Vicuña", "Animals"), w("Uywakuna", "Animals", "Animals"), w("Challwa", "Fish", "Animals"), w("Urpi", "Dove", "Animals"),
        w("Papa", "Potato", "Food"), w("Sara", "Corn", "Food"), w("Kiwicha", "Amaranth", "Food"), w("Kinwa", "Quinoa", "Food"), w("Uchu", "Chili pepper", "Food"), w("T'anta", "Bread", "Food"), w("Miski", "Honey", "Food"), w("Kachi", "Salt", "Food"), w("Aqha", "Chicha", "Food"), w("Mikuy", "Food or eat", "Food"), w("Upay", "To drink", "Food"), w("Q'uñi", "Hot", "Food"),
        w("Wasi", "House", "Home"), w("Punku", "Door", "Home"), w("Manka", "Cooking pot", "Home"), w("Kuchuna", "Knife", "Home"), w("Chuku", "Hat", "Home"), w("Unku / Wali", "Dress or tunic", "Home"), w("Chumpa", "Coat", "Home"), w("Lliklla", "Shawl", "Home"), w("Qullqi", "Money", "Home"), w("Qillqa", "Writing or book", "Home"),
        w("P'unchaw", "Day", "Time"), w("Tuta", "Night", "Time"), w("Kunan", "Today", "Time"), w("Qayna", "Yesterday", "Time"), w("Paqarin", "Tomorrow", "Time"), w("Wata", "Year", "Time"), w("Llaqta", "Town", "Time"), w("Ñan", "Road", "Time"), w("Hanaq", "Up", "Time"), w("Ukhu", "Down", "Time"),
        w("Riy", "To go", "Verbs"), w("Hamuy", "To come", "Verbs"), w("Puñuy", "To sleep", "Verbs"), w("Llamk'ay", "To work", "Verbs"), w("Pukllay", "To play", "Verbs"), w("Kusi", "Happy", "Verbs"), w("Llaki", "Sad", "Verbs"), w("Hatun", "Big", "Verbs"),
    )

    val categories: List<VocabularyCategory> = listOf(
        "Greetings", "Family", "Body", "Nature", "Animals", "Food", "Home", "Time", "Verbs",
    ).map { title -> VocabularyCategory(title, words.filter { it.category == title }) }

    private fun w(q: String, e: String, c: String) = VocabularyWord(q, e, c)
}
