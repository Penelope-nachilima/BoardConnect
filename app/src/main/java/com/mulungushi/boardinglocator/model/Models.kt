package com.mulungushi.boardinglocator.model

enum class UserRole {
    STUDENT,
    LANDLORD,
    ADMIN
}

data class AppUser(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val role: UserRole,
    val verified: Boolean = false
)

data class PropertyListing(
    val id: String,
    val landlordId: String,
    val landlordName: String,
    val landlordPhone: String,
    var title: String,
    var description: String,
    var pricePerMonth: Int,
    var address: String,
    var city: String,
    var university: String,
    var latitude: Double,
    var longitude: Double,
    var bedrooms: Int,
    var bathrooms: Int,
    var amenities: Set<String>,
    var houseRules: String,
    var available: Boolean,
    val photos: List<String> = emptyList()
)

data class Review(
    val id: String,
    val propertyId: String,
    val userId: String,
    val userName: String,
    val rating: Int,
    val comment: String
)

data class SearchFilter(
    val query: String = "",
    val university: String? = null,
    val maxPrice: Int? = null,
    val requiredAmenities: Set<String> = emptySet(),
    val onlyAvailable: Boolean = true
)
