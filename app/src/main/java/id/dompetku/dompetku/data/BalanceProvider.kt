package id.dompetku.dompetku.data

import id.dompetku.dompetku.data.model.Pocket

/**
 * Antarmuka penyedia saldo agar sinkronisasi API resmi (SNAP BI / e-wallet) dapat ditambahkan
 * di masa depan tanpa mengubah lapisan UI (ARSITEKTUR.md K5 & bagian 3.6).
 */
interface BalanceProvider {
    val providerId: String
    suspend fun fetchBalance(pocket: Pocket): Long
}

class ManualBalanceProvider(
    override val providerId: String,
) : BalanceProvider {
    override suspend fun fetchBalance(pocket: Pocket): Long = pocket.balance
}
