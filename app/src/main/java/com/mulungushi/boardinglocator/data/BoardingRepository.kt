package com.mulungushi.boardinglocator.data

import com.mulungushi.boardinglocator.model.AppUser
import com.mulungushi.boardinglocator.model.PropertyListing
import com.mulungushi.boardinglocator.model.Review
import com.mulungushi.boardinglocator.model.SearchFilter
import com.mulungushi.boardinglocator.model.UserRole
import java.util.Locale
import java.util.UUID

object BoardingRepository {
    val amenities = listOf("Wi-Fi", "Kitchen", "Parking", "Water", "Security", "Study desk")
    val universities = listOf(
        "Mulungushi University",
        "Copperbelt University (CBU)",
        "University of Zambia (UNZA)",
        "University of Lusaka (UNILUS)"
    )

    private val users = mutableListOf<AppUser>()
    private val properties = mutableListOf<PropertyListing>()
    private val reviews = mutableListOf<Review>()
    private val favoritesByUser = mutableMapOf<String, MutableSet<String>>()

    init {
        val landlordOne = AppUser(
            id = "landlord-1",
            name = "Grace Phiri",
            email = "grace@example.com",
            phone = "+260971000111",
            role = UserRole.LANDLORD,
            verified = true
        )
        val landlordTwo = AppUser(
            id = "landlord-2",
            name = "Joseph Banda",
            email = "joseph@example.com",
            phone = "+260966000222",
            role = UserRole.LANDLORD,
            verified = false
        )
        val landlordThree = AppUser(
            id = "landlord-3",
            name = "Beatrice Mwansa",
            email = "beatrice@example.com",
            phone = "+260955000333",
            role = UserRole.LANDLORD,
            verified = true
        )
        val landlordFour = AppUser(
            id = "landlord-4",
            name = "Miriam Tembo",
            email = "miriam@example.com",
            phone = "+260977000444",
            role = UserRole.LANDLORD,
            verified = true
        )
        users += listOf(landlordOne, landlordTwo, landlordThree, landlordFour)

        properties += PropertyListing(
            id = "property-1",
            landlordId = landlordOne.id,
            landlordName = landlordOne.name,
            landlordPhone = landlordOne.phone,
            title = "Mulungushi East Gate Boarding House",
            description = "Quiet student boarding house near the east gate with shared kitchen, reliable water, and study-friendly rooms.",
            pricePerMonth = 1800,
            address = "East Gate Road, Kabwe",
            city = "Kabwe",
            university = "Mulungushi University",
            latitude = -14.4339,
            longitude = 28.4464,
            bedrooms = 6,
            bathrooms = 3,
            amenities = setOf("Wi-Fi", "Kitchen", "Water", "Security", "Study desk"),
            houseRules = "No loud music after 21:00. Visitors must sign in.",
            available = true,
            photos = listOf("Exterior", "Bedroom", "Kitchen", "Bathroom")
        )
        properties += PropertyListing(
            id = "property-2",
            landlordId = landlordOne.id,
            landlordName = landlordOne.name,
            landlordPhone = landlordOne.phone,
            title = "Kabwe Campus Flats",
            description = "Self-contained rooms with parking and a short walk to public transport.",
            pricePerMonth = 2400,
            address = "Munkoyo Street, Kabwe",
            city = "Kabwe",
            university = "Mulungushi University",
            latitude = -14.4402,
            longitude = 28.4542,
            bedrooms = 4,
            bathrooms = 4,
            amenities = setOf("Parking", "Water", "Security"),
            houseRules = "Keep common areas clean. Rent due by the fifth day of each month.",
            available = true,
            photos = listOf("Exterior", "Bedroom", "Kitchen", "Bathroom")
        )
        properties += PropertyListing(
            id = "property-3",
            landlordId = landlordTwo.id,
            landlordName = landlordTwo.name,
            landlordPhone = landlordTwo.phone,
            title = "Central Student Lodge",
            description = "Budget-friendly boarding house in central Kabwe with easy access to shops and bus routes.",
            pricePerMonth = 1250,
            address = "Freedom Way, Kabwe",
            city = "Kabwe",
            university = "Mulungushi University",
            latitude = -14.4281,
            longitude = 28.4411,
            bedrooms = 8,
            bathrooms = 2,
            amenities = setOf("Kitchen", "Water"),
            houseRules = "No smoking indoors. Shared chores rotate weekly.",
            available = false,
            photos = listOf("Dorm room", "Courtyard")
        )
        properties += PropertyListing(
            id = "property-4",
            landlordId = landlordThree.id,
            landlordName = landlordThree.name,
            landlordPhone = landlordThree.phone,
            title = "CBU Riverside Student Residence",
            description = "Modern rooms for Copperbelt University students with secure entry, study desks, and quick transport access.",
            pricePerMonth = 2100,
            address = "Riverside, Kitwe",
            city = "Kitwe",
            university = "Copperbelt University (CBU)",
            latitude = -12.8059,
            longitude = 28.2416,
            bedrooms = 5,
            bathrooms = 3,
            amenities = setOf("Wi-Fi", "Kitchen", "Water", "Security", "Study desk"),
            houseRules = "Quiet hours after 22:00. No subletting.",
            available = true,
            photos = listOf("Front gate", "Bedroom", "Study desk")
        )
        properties += PropertyListing(
            id = "property-5",
            landlordId = landlordThree.id,
            landlordName = landlordThree.name,
            landlordPhone = landlordThree.phone,
            title = "Kitwe Kwacha Road Studios",
            description = "Compact self-contained studios for students who need privacy and reliable water.",
            pricePerMonth = 2750,
            address = "Kwacha Road, Kitwe",
            city = "Kitwe",
            university = "Copperbelt University (CBU)",
            latitude = -12.8177,
            longitude = 28.2364,
            bedrooms = 3,
            bathrooms = 3,
            amenities = setOf("Parking", "Water", "Security"),
            houseRules = "Visitors allowed until 20:30. Keep noise low during exam periods.",
            available = true,
            photos = listOf("Studio room", "Parking", "Bathroom")
        )
        properties += PropertyListing(
            id = "property-6",
            landlordId = landlordFour.id,
            landlordName = landlordFour.name,
            landlordPhone = landlordFour.phone,
            title = "UNZA Great East Road Lodge",
            description = "Student rooms near Great East Road with fast access to campus, shops, and public transport.",
            pricePerMonth = 3200,
            address = "Great East Road, Lusaka",
            city = "Lusaka",
            university = "University of Zambia (UNZA)",
            latitude = -15.3927,
            longitude = 28.3291,
            bedrooms = 7,
            bathrooms = 4,
            amenities = setOf("Wi-Fi", "Kitchen", "Parking", "Water", "Security"),
            houseRules = "Gate closes at 22:00. Keep shared kitchen clean.",
            available = true,
            photos = listOf("Exterior", "Shared kitchen", "Room")
        )
        properties += PropertyListing(
            id = "property-7",
            landlordId = landlordFour.id,
            landlordName = landlordFour.name,
            landlordPhone = landlordFour.phone,
            title = "Mass Media Student Rooms",
            description = "Affordable shared boarding rooms for UNZA students, close to transport and daily services.",
            pricePerMonth = 1700,
            address = "Mass Media, Lusaka",
            city = "Lusaka",
            university = "University of Zambia (UNZA)",
            latitude = -15.3974,
            longitude = 28.3482,
            bedrooms = 8,
            bathrooms = 3,
            amenities = setOf("Kitchen", "Water", "Security"),
            houseRules = "No parties. Shared cleaning schedule applies.",
            available = false,
            photos = listOf("Courtyard", "Room", "Kitchen")
        )
        properties += PropertyListing(
            id = "property-8",
            landlordId = landlordFour.id,
            landlordName = landlordFour.name,
            landlordPhone = landlordFour.phone,
            title = "UNILUS Silverest Heights",
            description = "Secure boarding house for University of Lusaka students with parking, study rooms, and quiet surroundings.",
            pricePerMonth = 2900,
            address = "Silverest, Lusaka",
            city = "Lusaka",
            university = "University of Lusaka (UNILUS)",
            latitude = -15.4332,
            longitude = 28.4627,
            bedrooms = 6,
            bathrooms = 4,
            amenities = setOf("Wi-Fi", "Parking", "Water", "Security", "Study desk"),
            houseRules = "Register visitors at the gate. No cooking in bedrooms.",
            available = true,
            photos = listOf("Gate", "Study room", "Bedroom")
        )

        reviews += Review(
            id = "review-1",
            propertyId = "property-1",
            userId = "student-seed",
            userName = "Chanda",
            rating = 5,
            comment = "Close to campus and the rooms are clean."
        )
        reviews += Review(
            id = "review-2",
            propertyId = "property-2",
            userId = "student-seed",
            userName = "Martha",
            rating = 4,
            comment = "Good security and reliable transport nearby."
        )
    }

    fun signInOrRegister(name: String, email: String, phone: String, role: UserRole): AppUser {
        val normalizedEmail = email.trim().lowercase(Locale.getDefault())
        users.firstOrNull { it.email.equals(normalizedEmail, ignoreCase = true) }?.let { return it }

        val user = AppUser(
            id = UUID.randomUUID().toString(),
            name = name.ifBlank { role.name.lowercase(Locale.getDefault()).replaceFirstChar { it.uppercase() } },
            email = normalizedEmail.ifBlank { "${UUID.randomUUID()}@demo.local" },
            phone = phone.ifBlank { "+260000000000" },
            role = role,
            verified = role != UserRole.LANDLORD
        )
        users += user
        return user
    }

    fun getUsers(role: UserRole? = null): List<AppUser> =
        users.filter { role == null || it.role == role }

    fun approveLandlord(userId: String) {
        val index = users.indexOfFirst { it.id == userId }
        if (index >= 0) {
            users[index] = users[index].copy(verified = true)
        }
    }

    fun getProperties(): List<PropertyListing> = properties.toList()

    fun getPropertiesForLandlord(landlordId: String): List<PropertyListing> =
        properties.filter { it.landlordId == landlordId }

    fun getProperty(propertyId: String): PropertyListing? =
        properties.firstOrNull { it.id == propertyId }

    fun search(filter: SearchFilter): List<PropertyListing> {
        val query = filter.query.trim().lowercase(Locale.getDefault())
        val university = filter.university?.trim().orEmpty()
        return properties.filter { listing ->
            val matchesQuery = query.isBlank() ||
                listing.title.lowercase(Locale.getDefault()).contains(query) ||
                listing.address.lowercase(Locale.getDefault()).contains(query) ||
                listing.city.lowercase(Locale.getDefault()).contains(query) ||
                listing.university.lowercase(Locale.getDefault()).contains(query)
            val matchesUniversity = university.isBlank() || listing.university.equals(university, ignoreCase = true)
            val matchesPrice = filter.maxPrice == null || listing.pricePerMonth <= filter.maxPrice
            val matchesAmenities = filter.requiredAmenities.all { listing.amenities.contains(it) }
            val matchesAvailability = !filter.onlyAvailable || listing.available
            matchesQuery && matchesUniversity && matchesPrice && matchesAmenities && matchesAvailability
        }.sortedWith(compareByDescending<PropertyListing> { it.available }.thenBy { it.pricePerMonth })
    }

    fun addProperty(
        landlord: AppUser,
        title: String,
        description: String,
        price: Int,
        address: String,
        city: String,
        university: String,
        latitude: Double,
        longitude: Double,
        bedrooms: Int,
        bathrooms: Int,
        amenities: Set<String>,
        rules: String
    ): PropertyListing {
        val listing = PropertyListing(
            id = UUID.randomUUID().toString(),
            landlordId = landlord.id,
            landlordName = landlord.name,
            landlordPhone = landlord.phone,
            title = title,
            description = description,
            pricePerMonth = price,
            address = address,
            city = city,
            university = university,
            latitude = latitude,
            longitude = longitude,
            bedrooms = bedrooms,
            bathrooms = bathrooms,
            amenities = amenities,
            houseRules = rules,
            available = true,
            photos = listOf("Room photo", "Outside photo")
        )
        properties.add(0, listing)
        return listing
    }

    fun setAvailability(propertyId: String, available: Boolean) {
        getProperty(propertyId)?.available = available
    }

    fun removeProperty(propertyId: String) {
        properties.removeAll { it.id == propertyId }
        reviews.removeAll { it.propertyId == propertyId }
        favoritesByUser.values.forEach { it.remove(propertyId) }
    }

    fun isFavorite(userId: String, propertyId: String): Boolean =
        favoritesByUser[userId]?.contains(propertyId) == true

    fun toggleFavorite(userId: String, propertyId: String): Boolean {
        val favorites = favoritesByUser.getOrPut(userId) { mutableSetOf() }
        return if (favorites.contains(propertyId)) {
            favorites.remove(propertyId)
            false
        } else {
            favorites.add(propertyId)
            true
        }
    }

    fun favorites(userId: String): List<PropertyListing> {
        val ids = favoritesByUser[userId].orEmpty()
        return properties.filter { ids.contains(it.id) }
    }

    fun addReview(user: AppUser, propertyId: String, rating: Int, comment: String) {
        reviews += Review(
            id = UUID.randomUUID().toString(),
            propertyId = propertyId,
            userId = user.id,
            userName = user.name,
            rating = rating.coerceIn(1, 5),
            comment = comment.ifBlank { "No comment provided." }
        )
    }

    fun reviewsFor(propertyId: String): List<Review> =
        reviews.filter { it.propertyId == propertyId }

    fun averageRating(propertyId: String): Double {
        val values = reviewsFor(propertyId)
        return if (values.isEmpty()) 0.0 else values.map { it.rating }.average()
    }
}
