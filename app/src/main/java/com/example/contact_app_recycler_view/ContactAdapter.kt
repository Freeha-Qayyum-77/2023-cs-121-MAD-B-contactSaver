package com.example.contact_app_recycler_view

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ContactAdapter(
    private val contactList: MutableList<Contact>,
    private val listener: OnContactActionListener
) : RecyclerView.Adapter<ContactAdapter.ContactViewHolder>() {

    private var filteredList = contactList.toMutableList()

    interface OnContactActionListener {
        fun onItemClick(contact: Contact)
        fun onEditClick(contact: Contact)
        fun onDeleteClick(contact: Contact)
    }

    class ContactViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvContactName: TextView = itemView.findViewById(R.id.tvContactName)
        val tvContactPhone: TextView = itemView.findViewById(R.id.tvContactPhone)
        val btnEdit: Button = itemView.findViewById(R.id.btnEdit)
        val btnDelete: Button = itemView.findViewById(R.id.btnDelete)
        val ivProfile: ImageView = itemView.findViewById(R.id.ivProfile)
    }

    fun filter(query: String) {
        filteredList = if (query.isEmpty()) {
            contactList.toMutableList()
        } else {
            contactList.filter {
                it.name.lowercase().contains(query.lowercase())
            }.toMutableList()
        }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ContactViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.activity_item_contact, parent, false)
        return ContactViewHolder(view)
    }

    override fun onBindViewHolder(holder: ContactViewHolder, position: Int) {
        val contact = filteredList[position]

        holder.tvContactName.text = contact.name
        holder.tvContactPhone.text = contact.phone

        // Set profile image
        if (!contact.photoUri.isNullOrEmpty()) {
            holder.ivProfile.setImageURI(Uri.parse(contact.photoUri))
        } else {
            holder.ivProfile.setImageResource(R.drawable.ic_person)
        }

        // Click listeners
        holder.itemView.setOnClickListener { listener.onItemClick(contact) }
        holder.btnEdit.setOnClickListener { listener.onEditClick(contact) }
        holder.btnDelete.setOnClickListener { listener.onDeleteClick(contact) }
    }

    override fun getItemCount(): Int = filteredList.size
}