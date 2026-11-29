package com.marvellous.MarvellousPortal.Entity;

public class BatchEntry
{
    private long id;
    private String name;
    private int fees;

    //Getter
    public long getId()
    {return id; }

    //Setter
    public void setId(long id)
    {this.id = id;  }

    //Getter
    public String getName()
    {return name;   }

    //Setter
    public void setName(String name)
    { this.name = name;    }

    //Getter
    public int getFees()
    { return fees;  }

    //Setter
    public void setFees(int fees)
    { this.fees = fees ; }

}
