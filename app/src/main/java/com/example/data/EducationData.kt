package com.example.data

import com.example.model.CheatMealPreset
import com.example.model.FoodSwapItem
import com.example.model.MythFactItem
import com.example.model.WorkoutScheduleItem

object EducationData {

    val foodSwaps: List<FoodSwapItem> = listOf(
        FoodSwapItem(
            id = "swap_1",
            category = "Minuman",
            fromName = "Es Kopi Susu Gula Aren (Regular)",
            fromCalories = 280,
            toName = "Es Americano / Kopi Susu Oat Less Sugar",
            toCalories = 85,
            tip = "Minta 'less sugar 25%' atau ganti susu full cream ke susu low fat/oat tanpa sirup."
        ),
        FoodSwapItem(
            id = "swap_2",
            category = "Minuman",
            fromName = "Boba Brown Sugar Milk Tea",
            fromCalories = 380,
            toName = "Es Cincau Susu Low Fat Tanpa Gula",
            toCalories = 130,
            tip = "Tetap dapat sensasi kenyal segar, tapi hemat hingga 250 kkal!"
        ),
        FoodSwapItem(
            id = "swap_3",
            category = "Camilan",
            fromName = "Gorengan Campur 2 pcs (Bakwan + Tahu Isi)",
            fromCalories = 280,
            toName = "Tahu Kukus 2 pcs / Edamame Rebus",
            toCalories = 145,
            tip = "Minyak jelantah menyumbang kalori tersembunyi besar; pilih versi kukus/rebus."
        ),
        FoodSwapItem(
            id = "swap_4",
            category = "Camilan",
            fromName = "Keripik Kentang Kemasan 1 Bungkus",
            fromCalories = 310,
            toName = "Popcorn Tanpa Karamel / Apel + Selai Kacang",
            toCalories = 140,
            tip = "Volume camilan tetap banyak, kenyang lebih lama karena ada serat alami."
        ),
        FoodSwapItem(
            id = "swap_5",
            category = "Olahan Protein",
            fromName = "Ayam Goreng Tepung Paha + Kulit",
            fromCalories = 390,
            toName = "Ayam Bakar Dada Tanpa Kulit",
            toCalories = 195,
            tip = "Proteinnya justru lebih tinggi, sementara lemak jenuhnya turun drastis."
        ),
        FoodSwapItem(
            id = "swap_6",
            category = "Olahan Protein",
            fromName = "Ikan Lele Goreng Kering",
            fromCalories = 320,
            toName = "Pepes Ikan / Ikan Kembung Bakar",
            toCalories = 180,
            tip = "Bumbu rempah pepes bikin nikmat tanpa menyerap minyak penggorengan."
        ),
        FoodSwapItem(
            id = "swap_7",
            category = "Saus & Topping",
            fromName = "Bumbu Kacang Penuh + Kerupuk Kaleng",
            fromCalories = 260,
            toName = "Bumbu Kacang 2 sdm Pisah + Sambal Tomat",
            toCalories = 105,
            tip = "Meminta saus/bumbu dipisah memberi kontrol penuh tanpa menghilangkan rasa."
        ),
        FoodSwapItem(
            id = "swap_8",
            category = "Saus & Topping",
            fromName = "Mayones Regular 2 sdm + Saus Keju",
            fromCalories = 220,
            toName = "Yogurt Plain + Perasan Nipis + Lada",
            toCalories = 45,
            tip = "Tetap creamy dan segar untuk salad atau roti lapis, tapi super ringan."
        )
    )

    val wartegTips: List<Pair<String, String>> = listOf(
        "Minta Nasi Setengah di Awal" to "Biasakan bilang 'nasi setengah ya Bu' sebelum disendok—hemat ~130–180 kkal tanpa terasa lapar.",
        "Pilih 1 Protein + 1 Sayur Berkuah/Tumis" to "Prioritaskan ikan bakar/tongkol/telur/ayam tanpa kulit + capcay, sayur asem, atau tumis kangkung.",
        "Hati-Hati 'Karbo Ganda'" to "Hindari menggabungkan nasi + mie goreng + perkedel kentang + orek manis dalam satu piring sekaligus.",
        "Waspada Kuah Santan & Minyak Menggenang" to "Ambil lauk bagian atas dan tiriskan sedikit minyak/kuah santannya; ambil sayur lebih banyak.",
        "Skip Kerupuk Sebagai Kebiasaan" to "1 kerupuk putih besar ~70–90 kkal dan hampir tanpa serat. Ganti dengan lalapan timun segar!"
    )

    val mythsVsFacts: List<MythFactItem> = listOf(
        MythFactItem(
            myth = "Makan malam di atas jam 7 bikin langsung gemuk.",
            fact = "Berat badan ditentukan oleh total kalori harian & mingguan, bukan jam makan. Yang penting tetap sesuai target kalori dan tidak terlalu dekat dengan waktu tidur agar nyaman di lambung."
        ),
        MythFactItem(
            myth = "Harus stop nasi total supaya berat badan turun.",
            fact = "Nasi putih tetap aman saat diet! Cukup atur porsinya (sekitar 1/4 piring atau 100g) dan lengkapi dengan protein + sayur supaya gula darah stabil."
        ),
        MythFactItem(
            myth = "Semakin sedikit makan (di bawah 1.000 kkal), makin cepat kurus sehat.",
            fact = "Defisit terlalu ekstrem membuat lemas, rambut rontok, metabolisme melambat, dan rawan makan berlebihan. Batas aman minimal 1.200 kkal/hari jauh lebih berkelanjutan."
        ),
        MythFactItem(
            myth = "Kalau sehari sempat cheat meal, diet langsung gagal total.",
            fact = "Satu kali makan lebih tinggi tidak merusak progres berminggu-minggu. Cukup nikmati dengan sadar dan kembali ke pola makan nyaman di waktu makan berikutnya—tanpa rasa bersalah!"
        ),
        MythFactItem(
            myth = "Timbangan naik 0,5 kg besok paginya artinya lemak bertambah.",
            fact = "Fluktuasi harian 0,5–1,5 kg sangat normal karena air, garam, pencernaan, atau siklus hormon. Pantau tren rata-rata mingguan, bukan angka satu hari."
        )
    )

    val cheatMealPresets: List<CheatMealPreset> = listOf(
        CheatMealPreset("cm_kopi", "Es Kopi Susu Gula Aren", 280, "1 gelas regular"),
        CheatMealPreset("cm_gorengan", "Gorengan (2 pcs)", 260, "Bakwan / tahu isi / tempe"),
        CheatMealPreset("cm_mie", "Mie Instan + Telur", 450, "1 bungkus + 1 telur"),
        CheatMealPreset("cm_martabak", "Martabak Manis (2 potong)", 420, "Cokelat kacang / keju"),
        CheatMealPreset("cm_boba", "Boba Milk Tea", 350, "1 gelas regular")
    )

    val defaultWorkoutSchedule: List<WorkoutScheduleItem> = listOf(
        WorkoutScheduleItem(
            dayIndex = 0, dayShort = "Sen", dayFull = "Senin",
            title = "Latihan Kekuatan Bodyweight (Upper & Core)",
            duration = "25–30 mnt", category = "Kekuatan",
            detail = "Push-up lutut, plank, glute bridge, superman hold (3 set santai)."
        ),
        WorkoutScheduleItem(
            dayIndex = 1, dayShort = "Sel", dayFull = "Selasa",
            title = "Kardio Jalan Cepat",
            duration = "30 mnt", category = "Kardio",
            detail = "Jalan cepat di taman, treadmill, atau indoor walking workout ~3.500 langkah."
        ),
        WorkoutScheduleItem(
            dayIndex = 2, dayShort = "Rab", dayFull = "Rabu",
            title = "Istirahat & Peregangan Ringan",
            duration = "10 mnt", category = "Istirahat",
            detail = "Stretching bahu, pinggang, dan kaki agar otot pulih optimal.",
            isRest = true
        ),
        WorkoutScheduleItem(
            dayIndex = 3, dayShort = "Kam", dayFull = "Kamis",
            title = "Latihan Kekuatan Bodyweight (Lower Body)",
            duration = "25–30 mnt", category = "Kekuatan",
            detail = "Squat, reverse lunge, wall sit, calf raises (3 set sesuai ritme tubuh)."
        ),
        WorkoutScheduleItem(
            dayIndex = 4, dayShort = "Jum", dayFull = "Jumat",
            title = "Kardio Jalan Cepat / Dance Cardio",
            duration = "30 mnt", category = "Kardio",
            detail = "Jalan cepat sore atau low-impact dance cardio yang seru."
        ),
        WorkoutScheduleItem(
            dayIndex = 5, dayShort = "Sab", dayFull = "Sabtu",
            title = "Olahraga Pilihan (Pilates / Yoga / Badminton)",
            duration = "30–45 mnt", category = "Pilihan",
            detail = "Pilih aktivitas gerak yang paling kamu nikmati di akhir pekan!"
        ),
        WorkoutScheduleItem(
            dayIndex = 6, dayShort = "Min", dayFull = "Minggu",
            title = "Istirahat Penuh & Refleksi Mingguan",
            duration = "Santai", category = "Istirahat",
            detail = "Nikmati waktu istirahat, cek timbangan pagi, dan siapkan rencana minggu depan.",
            isRest = true
        )
    )

    val aiQuickPrompts: List<String> = listOf(
        "Rekomendasi menu warteg di bawah 450 kkal",
        "Pengen ngemil manis tapi tetap aman",
        "Ide makan malam cepat tanpa kompor"
    )
}
