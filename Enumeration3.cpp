#include <iostream>
using namespace std;

enum Days
{
    Monday,
    Tuesday,
    wednesday,
    thursday,
    friday,
    saturday,
    sunday
};


int main()
{
    enum Days input = Tuesday;

    switch(input)
    {
        case Monday:
        cout<<"Today is Monday\n";
        break;

        case Tuesday:
        cout<<"Today is Tuesday\n";     
        break;

        case wednesday:
        cout<<"Today is wednesday\n";        
        break;

    }
    return 0;
}