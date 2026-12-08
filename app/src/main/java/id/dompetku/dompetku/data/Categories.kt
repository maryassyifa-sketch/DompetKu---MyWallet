package id.dompetku.dompetku.data

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import id.dompetku.dompetku.R
import id.dompetku.dompetku.data.model.TransactionEntry

data class CategoryInfo(
    val key: String,
    val type: String,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val iconRes: Int,
)

/**
 * Daftar kategori statis pengeluaran (8) & pemasukan (4) sesuai ARSITEKTUR.md bagian 3.7.
 */
object Categories {
    val expense: List<CategoryInfo> = listOf(
        CategoryInfo("makan", TransactionEntry.TYPE_EXPENSE, R.string.cat_makan, R.drawable.ic_cat_makan),
        CategoryInfo("transportasi", TransactionEntry.TYPE_EXPENSE, R.string.cat_transportasi, R.drawable.ic_cat_transportasi),
        CategoryInfo("belanja", TransactionEntry.TYPE_EXPENSE, R.string.cat_belanja, R.drawable.ic_cat_belanja),
        CategoryInfo("tagihan", TransactionEntry.TYPE_EXPENSE, R.string.cat_tagihan, R.drawable.ic_cat_tagihan),
        CategoryInfo("hiburan", TransactionEntry.TYPE_EXPENSE, R.string.cat_hiburan, R.drawable.ic_cat_hiburan),
        CategoryInfo("kesehatan", TransactionEntry.TYPE_EXPENSE, R.string.cat_kesehatan, R.drawable.ic_cat_kesehatan),
        CategoryInfo("pendidikan", TransactionEntry.TYPE_EXPENSE, R.string.cat_pendidikan, R.drawable.ic_cat_pendidikan),
        CategoryInfo("lainnya_keluar", TransactionEntry.TYPE_EXPENSE, R.string.cat_lainnya_keluar, R.drawable.ic_cat_lainnya_keluar),
    )

    val income: List<CategoryInfo> = listOf(
        CategoryInfo("gaji", TransactionEntry.TYPE_INCOME, R.string.cat_gaji, R.drawable.ic_cat_gaji),
        CategoryInfo("bonus", TransactionEntry.TYPE_INCOME, R.string.cat_bonus, R.drawable.ic_cat_bonus),
        CategoryInfo("hadiah", TransactionEntry.TYPE_INCOME, R.string.cat_hadiah, R.drawable.ic_cat_hadiah),
        CategoryInfo("lainnya_masuk", TransactionEntry.TYPE_INCOME, R.string.cat_lainnya_masuk, R.drawable.ic_cat_lainnya_masuk),
    )

    val all: List<CategoryInfo> = expense + income

    private val byKeyMap: Map<String, CategoryInfo> = all.associateBy { it.key }

    fun findByKey(key: String?): CategoryInfo? = key?.let { byKeyMap[it] }

    fun byType(type: String): List<CategoryInfo> =
        if (type == TransactionEntry.TYPE_INCOME) income else expense
}
