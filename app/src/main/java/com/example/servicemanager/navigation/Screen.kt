package com.example.servicemanager.navigation

sealed class Screen(val route: String) {
    object Main : Screen("main")
    object AddDevice : Screen("add_device")
    object EditDevice : Screen("edit_device/{deviceId}") {
        fun createRoute(deviceId: Long) = "edit_device/$deviceId"
    }
    object DeviceDetail : Screen("device_detail/{deviceId}") {
        fun createRoute(deviceId: Long) = "device_detail/$deviceId"
    }
    object Report : Screen("report")
    
    // Consumables
    object Consumables : Screen("consumables")
    object AddConsumable : Screen("add_consumable")
    object EditConsumable : Screen("edit_consumable/{consumableId}") {
        fun createRoute(consumableId: Long) = "edit_consumable/$consumableId"
    }
    object ConsumableDetail : Screen("consumable_detail/{consumableId}") {
        fun createRoute(consumableId: Long) = "consumable_detail/$consumableId"
    }

    // Data Transfer
    object TransferHub : Screen("transfer_hub")
    object SendData : Screen("send_data")
    object ReceiveData : Screen("receive_data")
}
