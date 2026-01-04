package com.example.petchat.homeScreen

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.petchat.R

//adapter that sets the content of the home screen's recycler view of chats
class HomeAdapter(private var chatList: ArrayList<HomeItem>, private val c:Context) : RecyclerView.Adapter<HomeAdapter.ListViewHolder>()  {

    //function to be called when the item is clicked
    var onItemClick : ((HomeItem) -> Unit)? = null

    //instantiate home item and return the viewholder
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ListViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(
            R.layout.home_item,
            parent, false)

        return ListViewHolder(itemView)
    }

    //set the contents of the item at the given position
    override fun onBindViewHolder(holder: ListViewHolder, position: Int) {

        val chat : HomeItem = chatList[position]

        val pfpId = c.resources.getIdentifier(chat.profilePictureName, "drawable", c.packageName)
        holder.pfp.setImageResource(pfpId)

        holder.usn.text = chat.thatUser

        holder.itemView.setOnClickListener{
            onItemClick?.invoke(chat)
        }
    }

    override fun getItemCount(): Int {
        return chatList.size
    }

    //custom ViewHolder with the elements of the home item layout
    public class ListViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView){
        val pfp : ImageView = itemView.findViewById(R.id.pfp)
        val usn : TextView = itemView.findViewById(R.id.username)
    }
}