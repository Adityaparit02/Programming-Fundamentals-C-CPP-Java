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

    enum Days today = saturday;

    cout<<today<<endl;
    return 0;
}